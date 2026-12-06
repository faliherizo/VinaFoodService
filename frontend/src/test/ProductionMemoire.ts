import { ErreurApi, type ErreurDeChamp } from "../commun/domaine/erreur/ErreursApi";
import type { ProductionGateway } from "../production/application/port/ProductionGateway";
import type {
  CorrectionPerte, Denree, JourneeProduction, Mets, NouveauSurplus, NouvellePerte, PageListe, ParametresProduction, Perte,
  ReemploiSurplus, ReferencesProduction, ReglageProduction, SaisieProductionRepas, Site, Surplus,
} from "../production/domaine/modele/Production";
import type { DemandeRecommandation, RecommandationRepas } from "../production/domaine/modele/Recommandation";

const INVALIDE = "commun.validation.invalide";
const TAILLE = 10;

function refuser(erreurs: readonly ErreurDeChamp[]): void {
  if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
}

function positif(saisie: string): boolean {
  const valeur = Number(saisie.replace(",", "."));
  return saisie.trim() !== "" && Number.isFinite(valeur) && valeur > 0;
}

function page<T>(elements: readonly T[], numero: number): PageListe<T> {
  return { elements: elements.slice((numero - 1) * TAILLE, numero * TAILLE), page: numero,
    totalPages: Math.max(1, Math.ceil(elements.length / TAILLE)) };
}

/** Lectures que la doublure peut faire échouer. */
export type LectureProduction = "journee" | "surplus" | "pertes" | "mets" | "denrees" | "parametres" | "reemplois"
  | "recommandation";

/** Données servies par la doublure. */
export interface DonneesProduction {
  readonly sites?: readonly Site[];
  readonly references?: ReferencesProduction;
  readonly mets?: readonly Mets[];
  readonly denrees?: readonly Denree[];
  readonly journee?: JourneeProduction;
  readonly surplus?: readonly Surplus[];
  readonly pertes?: readonly Perte[];
  /** Réemplois proposés par le menu (VF-19) ; absent : aucun surplus n'en a. */
  readonly reemplois?: readonly ReemploiSurplus[];
  readonly parametres?: ParametresProduction;
  /** Recommandation rendue pour une demande ; absente : repas non prévu, sans menu. */
  readonly recommandation?: (demande: DemandeRecommandation) => RecommandationRepas;
  /** Les lectures des références échouent. */
  readonly panneReferences?: Error;
  /** L'enregistrement de la production échoue de cette erreur. */
  readonly refusProduction?: Error;
  /** Lectures en panne dès le départ. */
  readonly pannes?: Readonly<Partial<Record<LectureProduction, Error>>>;
}

export const REFERENCES_VIDES: ReferencesProduction = { typesRepas: [], categoriesPerte: [], causesPerte: [], unites: [], lieux: [],
  cataloguesManquants: ["production.types-repas", "production.categories-perte", "production.causes-perte"] };

/**
 * Doublure en mémoire : mêmes refus que l'API pour ce que l'écran contrôle (400 par champ, dépassement EF-63 à confirmer, version
 * dépassée 409 nommant l'auteur). Retient les écritures pour que les essais les vérifient.
 */
export class ProductionMemoire implements ProductionGateway {
  readonly productions: SaisieProductionRepas[] = [];
  readonly surplusEnregistres: NouveauSurplus[] = [];
  readonly pertesEnregistrees: NouvellePerte[] = [];
  readonly corrections: CorrectionPerte[] = [];
  readonly recherches: string[] = [];
  /** Demandes de recommandation reçues, dans l'ordre. */
  readonly demandesRecommandation: DemandeRecommandation[] = [];
  /** Lectures en panne ; un essai peut en ajouter en cours de route. */
  readonly pannes: Map<LectureProduction, Error>;
  private parametres: ParametresProduction;
  private compteur = 0;

  constructor(private readonly donnees: DonneesProduction = {}) {
    this.parametres = donnees.parametres ?? { seuilEcartPourcentage: 10, dureeConservationSurplusJours: 2, version: 0 };
    this.pannes = new Map(Object.entries(donnees.pannes ?? {}) as [LectureProduction, Error][]);
  }

  /** Une autre personne enregistre les paramètres : la version lue par l'écran devient dépassée. */
  remplacerAilleurs(parametres: ParametresProduction): void {
    this.parametres = parametres;
  }

  listerSites(): Promise<readonly Site[]> {
    return Promise.resolve(this.donnees.sites ?? []);
  }

  references(): Promise<ReferencesProduction> {
    if (this.donnees.panneReferences !== undefined) return Promise.reject(this.donnees.panneReferences);
    return Promise.resolve(this.donnees.references ?? REFERENCES_VIDES);
  }

  mets(numero: number): Promise<PageListe<Mets>> {
    return this.lire("mets", () => page(this.donnees.mets ?? [], numero));
  }

  denrees(texte: string): Promise<readonly Denree[]> {
    this.recherches.push(texte);
    return this.lire("denrees", () => (this.donnees.denrees ?? []).filter((denree) => denree.nom.toLowerCase().includes(texte.toLowerCase())));
  }

  journee(siteId: string, jour: string): Promise<JourneeProduction> {
    return this.lire("journee", () => this.donnees.journee ?? { siteId, jour,
      seuilEcartPourcentage: this.parametres.seuilEcartPourcentage, productions: [] });
  }

  enregistrerProduction(saisie: SaisieProductionRepas): Promise<void> {
    return this.executer(() => {
      if (this.donnees.refusProduction !== undefined) throw this.donnees.refusProduction;
      refuser(saisie.lignes.flatMap((ligne, rang) => (positif(ligne.planifiee) || ligne.planifiee.trim() === "0" ? []
        : [{ champ: `lignes[${String(rang)}].planifiee`, code: "production.production.planifiee-invalide" }])));
      this.productions.push(saisie);
    });
  }

  surplus(_siteId: string, _jour: string, numero: number): Promise<PageListe<Surplus>> {
    return this.lire("surplus", () => page(this.donnees.surplus ?? [], numero));
  }

  reemplois(): Promise<readonly ReemploiSurplus[]> {
    return this.lire("reemplois", () => [...(this.donnees.reemplois ?? [])]);
  }

  enregistrerSurplus(nouveau: NouveauSurplus): Promise<string> {
    return this.executer(() => {
      refuser([
        ...(nouveau.recetteId === "" ? [{ champ: "recetteId", code: "production.surplus.mets-inconnu" }] : []),
        ...(positif(nouveau.portions) ? [] : [{ champ: "portions", code: "production.surplus.portions-invalides" }]),
        ...(nouveau.lieuId === "" ? [{ champ: "lieuId", code: "production.surplus.lieu-inconnu" }] : []),
      ]);
      this.surplusEnregistres.push(nouveau);
      return this.identifiant("surplus");
    });
  }

  pertes(_siteId: string, _jour: string, numero: number): Promise<PageListe<Perte>> {
    return this.lire("pertes", () => page(this.donnees.pertes ?? [], numero));
  }

  enregistrerPerte(nouvelle: NouvellePerte): Promise<string> {
    return this.executer(() => {
      refuser([
        ...(nouvelle.objetId === "" ? [{ champ: "objet.id", code: "production.perte.objet-inconnu" }] : []),
        ...(positif(nouvelle.quantite) ? [] : [{ champ: "quantite", code: "production.perte.quantite-invalide" }]),
        ...(nouvelle.categorieId === "" ? [{ champ: "categorieId", code: "production.perte.categorie-inconnue" }] : []),
        ...(nouvelle.causeId === "" ? [{ champ: "causeId", code: "production.perte.cause-inconnue" }] : []),
      ]);
      this.refuserDepassement(nouvelle.nature, nouvelle.objetId, nouvelle.quantite, nouvelle.confirmerDepassement);
      this.pertesEnregistrees.push(nouvelle);
      return this.identifiant("perte");
    });
  }

  corrigerPerte(correction: CorrectionPerte): Promise<string> {
    return this.executer(() => {
      const perte = (this.donnees.pertes ?? []).find((candidate) => candidate.id === correction.perteId);
      if (perte === undefined) throw new ErreurApi(404, "production.perte.introuvable");
      refuser(correction.motif.trim().length < 2 ? [{ champ: "motif", code: "production.perte.motif-invalide" }] : []);
      this.refuserDepassement(perte.objet.nature, perte.objet.id, correction.quantite, correction.confirmerDepassement);
      this.corrections.push(correction);
      return this.identifiant("correction");
    });
  }

  lireParametres(): Promise<ParametresProduction> {
    return this.lire("parametres", () => this.parametres);
  }

  remplacerParametres(reglage: ReglageProduction, version: number): Promise<void> {
    return this.executer(() => {
      if (version !== this.parametres.version) {
        throw new ErreurApi(409, "commun.modification-concurrente", [], { auteur: "Autre personne", modifieLe: "2026-12-01T10:00:00Z" });
      }
      refuser(Number(reglage.seuilEcartPourcentage) > 100 ? [{ champ: "seuilEcartPourcentage", code: "production.parametres.seuil-invalide" }] : []);
      this.parametres = { seuilEcartPourcentage: Number(reglage.seuilEcartPourcentage),
        dureeConservationSurplusJours: Number(reglage.dureeConservationSurplusJours), version: version + 1 };
    });
  }

  /** EF-63 : la perte d'un mets dépasse sa production enregistrée du jour, sans confirmation. */
  private refuserDepassement(nature: string, objetId: string, quantite: string, confirme: boolean): void {
    const produite = (this.donnees.journee?.productions ?? []).filter((ligne) => ligne.recetteId === objetId)
      .reduce((total, ligne) => total + (ligne.produite ?? 0), 0);
    if (nature === "METS" && !confirme && Number(quantite) > produite) {
      refuser([{ champ: "quantite", code: "production.perte.depasse-production" }]);
    }
  }

  recommandation(demande: DemandeRecommandation): Promise<RecommandationRepas> {
    this.demandesRecommandation.push(demande);
    return this.lire("recommandation", () => this.donnees.recommandation?.(demande) ?? { menuPublie: false, presences: null, mets: [] });
  }

  private lire<T>(lecture: LectureProduction, valeur: () => T): Promise<T> {
    const panne = this.pannes.get(lecture);
    return panne === undefined ? Promise.resolve(valeur()) : Promise.reject(panne);
  }

  private identifiant(prefixe: string): string {
    this.compteur += 1;
    return `${prefixe}-${String(this.compteur)}`;
  }

  private executer<T>(action: () => T): Promise<T> {
    try {
      return Promise.resolve(action());
    } catch (erreur) {
      return Promise.reject(erreur instanceof Error ? erreur : new Error(String(erreur)));
    }
  }
}
