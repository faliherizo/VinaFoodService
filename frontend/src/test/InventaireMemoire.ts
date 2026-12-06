import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { InventaireGateway } from "../inventaire/application/port/InventaireGateway";
import type {
  LigneBilan, LignePrise, Mouvement, PageListe, ParametresInventaire, Periode, PositionDenree, Prise, PriseResume, ReferencesInventaire,
  SaisieAjustement, SaisieComptage, SaisieParametres, SyntheseSite, ValeurSite,
} from "../inventaire/domaine/modele/Inventaire";
import { nombreSaisi } from "../inventaire/domaine/regle/quantites";

const INVALIDE = "commun.validation.invalide";
const TAILLE = 20;

/**
 * Contenu de la doublure : un seul site connu (`synthese.siteId`) ; `positions`, `mouvements`, `bilan`, `prises` valent pour lui ;
 * `prise` et `lignes` décrivent la prise lue. `panne` fait échouer toute lecture (service indisponible).
 */
export interface ContenuInventaire {
  readonly references?: ReferencesInventaire;
  readonly parametres?: ParametresInventaire;
  readonly valeurs?: readonly ValeurSite[];
  readonly synthese?: SyntheseSite;
  readonly positions?: readonly PositionDenree[];
  readonly mouvements?: readonly Mouvement[];
  readonly bilan?: readonly LigneBilan[];
  readonly prises?: readonly PriseResume[];
  readonly prise?: Prise;
  readonly lignes?: readonly LignePrise[];
  readonly panne?: Error;
}

type ContenuComplet = Required<Omit<ContenuInventaire, "panne" | "synthese" | "prise">> & Pick<ContenuInventaire, "panne" | "synthese" | "prise">;

const VIDE: ContenuComplet = { references: { motifs: [], periodicites: [], unites: [] },
  parametres: { seuilEcart: 10, comptageAveugle: true, version: 0 }, valeurs: [], positions: [], mouvements: [], bilan: [], prises: [], lignes: [] };

function page<T>(elements: readonly T[], numero: number): PageListe<T> {
  return { elements: elements.slice((numero - 1) * TAILLE, numero * TAILLE), page: numero, totalPages: Math.max(1, Math.ceil(elements.length / TAILLE)) };
}

/** Écart en % au théorique ; `null` sur un théorique nul. */
function pourcentage(compte: number, theorique: number): number | null {
  return theorique === 0 ? null : Math.round(((compte - theorique) / theorique) * 1000) / 10;
}

/** Doublure en mémoire de l'API de l'inventaire : mêmes refus que le serveur (400 par champ, 404, 409). */
export class InventaireMemoire implements InventaireGateway {
  private readonly contenu: ContenuComplet;
  private lignes: LignePrise[];
  private prise: Prise | undefined;
  /** Théoriques des articles de la prise (denrée → quantité), connus du serveur seul. */
  readonly theoriques = new Map<string, number>();
  readonly ajustements: SaisieAjustement[] = [];
  readonly comptages: { denreeId: string; saisie: SaisieComptage }[] = [];
  readonly parametresEnregistres: { saisie: SaisieParametres; version: number }[] = [];
  readonly periodes: Periode[] = [];

  constructor(contenu: ContenuInventaire = {}) {
    this.contenu = { ...VIDE, ...contenu };
    this.lignes = [...this.contenu.lignes];
    this.prise = this.contenu.prise;
  }

  private lecture<T>(valeur: () => T): Promise<T> {
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    try {
      return Promise.resolve(valeur());
    } catch (erreur) {
      return Promise.reject(erreur instanceof Error ? erreur : new Error(String(erreur)));
    }
  }

  private exigerSite(siteId: string): void {
    if (this.contenu.synthese?.siteId !== siteId) throw new ErreurApi(404, "inventaire.site.introuvable");
  }

  private exigerPrise(priseId: string): Prise {
    if (this.prise?.id !== priseId) throw new ErreurApi(404, "inventaire.prise.introuvable");
    return this.prise;
  }

  lireReferences(): Promise<ReferencesInventaire> {
    return this.lecture(() => this.contenu.references);
  }

  lireParametres(): Promise<ParametresInventaire> {
    return this.lecture(() => this.contenu.parametres);
  }

  remplacerParametres(saisie: SaisieParametres, version: number): Promise<void> {
    this.parametresEnregistres.push({ saisie, version });
    if (version !== this.contenu.parametres.version) {
      return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Autre personne", modifieLe: "2026-12-04T15:00:00Z" }));
    }
    const seuil = nombreSaisi(saisie.seuilEcart);
    if (seuil === null || !Number.isInteger(seuil) || seuil < 1 || seuil > 100) {
      return Promise.reject(new ErreurApi(400, INVALIDE, [{ champ: "seuilEcart", code: "inventaire.seuil.invalide" }]));
    }
    return Promise.resolve();
  }

  listerValeurs(): Promise<readonly ValeurSite[]> {
    return this.lecture(() => [...this.contenu.valeurs]);
  }

  lireSynthese(siteId: string): Promise<SyntheseSite> {
    return this.lecture(() => {
      const synthese = this.contenu.synthese;
      if (synthese?.siteId !== siteId) throw new ErreurApi(404, "inventaire.site.introuvable");
      return synthese;
    });
  }

  listerPositions(siteId: string, numero: number): Promise<PageListe<PositionDenree>> {
    return this.lecture(() => {
      this.exigerSite(siteId);
      return page(this.contenu.positions, numero);
    });
  }

  listerMouvements(siteId: string, periode: Periode, numero: number): Promise<PageListe<Mouvement>> {
    this.periodes.push(periode);
    return this.lecture(() => {
      this.exigerSite(siteId);
      return page(this.contenu.mouvements, numero);
    });
  }

  lireBilan(siteId: string, periode: Periode, numero: number): Promise<PageListe<LigneBilan>> {
    this.periodes.push(periode);
    return this.lecture(() => {
      this.exigerSite(siteId);
      if (periode.du !== "" && periode.au !== "" && periode.du > periode.au) {
        throw new ErreurApi(400, INVALIDE, [{ champ: "du", code: "inventaire.periode.invalide" }]);
      }
      return page(this.contenu.bilan, numero);
    });
  }

  ajuster(siteId: string, saisie: SaisieAjustement): Promise<string> {
    this.ajustements.push(saisie);
    const quantite = nombreSaisi(saisie.quantite);
    const erreurs = [
      ...(quantite === null || quantite === 0 ? [{ champ: "quantite", code: "inventaire.quantite.invalide" }] : []),
      ...(saisie.motifId === "" ? [{ champ: "motifId", code: "inventaire.motif.inconnu" }] : []),
      ...(saisie.commentaire.length > 500 ? [{ champ: "commentaire", code: "inventaire.commentaire.trop-long" }] : []),
    ];
    if (erreurs.length > 0) return Promise.reject(new ErreurApi(400, INVALIDE, erreurs));
    return this.lecture(() => {
      this.exigerSite(siteId);
      return `m-${String(this.ajustements.length)}`;
    });
  }

  listerPrises(siteId: string, numero: number): Promise<PageListe<PriseResume>> {
    return this.lecture(() => {
      this.exigerSite(siteId);
      return page(this.contenu.prises, numero);
    });
  }

  commencerPrise(siteId: string, periodiciteId: string): Promise<string> {
    return this.lecture(() => {
      this.exigerSite(siteId);
      if (periodiciteId === "") throw new ErreurApi(400, INVALIDE, [{ champ: "periodiciteId", code: "inventaire.periodicite.inconnue" }]);
      if (this.contenu.synthese?.priseEnCours != null) throw new ErreurApi(409, "inventaire.prise.deja-en-cours");
      // La prise prête à compter de la doublure tient lieu de prise nouvellement commencée.
      return this.prise?.id ?? "p-nouvelle";
    });
  }

  lirePrise(priseId: string): Promise<Prise> {
    return this.lecture(() => this.exigerPrise(priseId));
  }

  listerLignes(priseId: string, numero: number): Promise<PageListe<LignePrise>> {
    return this.lecture(() => {
      this.exigerPrise(priseId);
      return page(this.lignes, numero);
    });
  }

  compter(priseId: string, denreeId: string, saisie: SaisieComptage): Promise<LignePrise> {
    this.comptages.push({ denreeId, saisie });
    return this.lecture(() => {
      const prise = this.exigerPrise(priseId);
      if (prise.etat === "TERMINEE") throw new ErreurApi(409, "inventaire.prise.terminee");
      const quantite = nombreSaisi(saisie.quantite);
      if (quantite === null || quantite < 0) throw new ErreurApi(400, INVALIDE, [{ champ: "quantite", code: "inventaire.quantite.invalide" }]);
      return this.enregistrer(prise, denreeId, quantite, saisie.confirme);
    });
  }

  private enregistrer(prise: Prise, denreeId: string, quantite: number, confirme: boolean): LignePrise {
    const ligne = this.lignes.find((candidate) => candidate.denreeId === denreeId);
    if (ligne === undefined) throw new ErreurApi(400, INVALIDE, [{ champ: "denreeId", code: "inventaire.denree.inconnue" }]);
    const theorique = this.theoriques.get(denreeId) ?? quantite;
    const ecart = pourcentage(quantite, theorique);
    const horsSeuil = ecart === null ? quantite !== 0 && theorique === 0 : Math.abs(ecart) > prise.seuilEcart;
    const aConfirmer = horsSeuil && !confirme;
    const revelee = aConfirmer || !prise.comptageAveugle;
    const suivante: LignePrise = { ...ligne, quantite, aConfirmer, theorique: revelee ? theorique : null,
      ecart: revelee ? quantite - theorique : null, ecartPourcentage: revelee ? ecart : null };
    this.lignes = this.lignes.map((candidate) => (candidate.denreeId === denreeId ? suivante : candidate));
    this.prise = { ...prise, comptees: this.lignes.filter((candidate) => candidate.quantite !== null).length,
      aConfirmer: this.lignes.filter((candidate) => candidate.aConfirmer).length };
    return suivante;
  }

  terminerPrise(priseId: string): Promise<Prise> {
    return this.lecture(() => {
      const prise = this.exigerPrise(priseId);
      if (prise.comptees === 0) throw new ErreurApi(409, "inventaire.prise.aucun-comptage");
      if (prise.aConfirmer > 0) throw new ErreurApi(409, "inventaire.prise.ecarts-a-confirmer");
      this.prise = { ...prise, etat: "TERMINEE", termineeLe: "2026-12-04T14:00:00Z" };
      return this.prise;
    });
  }
}
