import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { PrevisionPresencesGateway } from "../prevision/application/port/PresencesGateway";
import type {
  Facteur, NatureFacteur, NouveauFacteur, ParametresPrevision, PeriodeSite, PrevisionPresences, ReglagePrevision, SaisiePresence,
  TypesPrevision,
} from "../prevision/domaine/modele/Prevision";
import type {
  DemandePopularite, ParametresPopularite, PopulariteSite, ReglagePopularite,
} from "../prevision/domaine/modele/Popularite";
import type {
  DemandeQuantites, ParametresQuantites, QuantitesRepas, ReglageQuantites,
} from "../prevision/domaine/modele/Quantites";

const INVALIDE = "commun.validation.invalide";
const STRATEGIES = ["contingents", "correction-ecarts"];
const STRATEGIES_POPULARITE = ["parts-observees"];
const POPULARITE_VIERGE: PopulariteSite = { strategie: "parts-observees", version: 0, typesPlatDesignes: true, typesPlat: [],
  configurations: [], popularite: null };
const STRATEGIES_QUANTITES = ["consommation-observee", "parts-prevues"];

function quantitesVides(demande: DemandeQuantites): QuantitesRepas {
  return { strategie: "consommation-observee", version: 0, deduireSurplus: false, jour: demande.jour, typeRepasId: demande.typeRepasId,
    menuPublie: false, frequentation: null, mets: [] };
}

function entier(saisie: string, minimum: number, maximum: number): boolean {
  const valeur = Number(saisie);
  return saisie.trim() !== "" && Number.isInteger(valeur) && valeur >= minimum && valeur <= maximum;
}

function refuser(erreurs: readonly { readonly champ: string; readonly code: string }[]): void {
  if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
}

/** Données servies par la doublure : la prévision rendue telle quelle, les types et paramètres de départ. */
export interface DonneesPresences {
  readonly prevision?: PrevisionPresences;
  readonly types?: TypesPrevision;
  readonly facteurs?: readonly Facteur[];
  readonly parametres?: ParametresPrevision;
  /** La lecture de la prévision échoue. */
  readonly panne?: Error;
  /** Popularité rendue pour une demande ; absente : aucune configuration observée. */
  readonly popularite?: (demande: DemandePopularite) => PopulariteSite;
  readonly parametresPopularite?: ParametresPopularite;
  /** Quantités rendues pour une demande ; absentes : aucun menu, aucune prévision. */
  readonly quantites?: (demande: DemandeQuantites) => QuantitesRepas;
  readonly parametresQuantites?: ParametresQuantites;
  /** Le site n'est plus ouvert (fermé entre-temps) : saisie et déclaration refusées sur `siteId`. */
  readonly siteFerme?: boolean;
}

/**
 * Doublure en mémoire : mêmes refus que l'API (400 par champ, facteur inconnu 404, version dépassée 409 nommant l'auteur). Retient
 * les présences saisies pour que les essais les vérifient.
 */
export class PresencesMemoire implements PrevisionPresencesGateway {
  readonly presences: SaisiePresence[] = [];
  readonly periodes: PeriodeSite[] = [];
  private facteurs: Facteur[];
  private parametres: ParametresPrevision;
  private parametresPopularite: ParametresPopularite;
  private parametresQuantites: ParametresQuantites;
  /** Demandes de quantités reçues, dans l'ordre. */
  readonly demandesQuantites: DemandeQuantites[] = [];
  /** Défini par un essai : la lecture des quantités échoue. */
  panneQuantites: Error | undefined;
  /** Demandes de popularité reçues, dans l'ordre. */
  readonly demandesPopularite: DemandePopularite[] = [];
  /** Défini par un essai : la lecture de la popularité échoue. */
  pannePopularite: Error | undefined;
  private compteur = 0;
  /** Défini par un essai : la lecture des paramètres échoue (ex. au rechargement après un conflit). */
  panneParametres: Error | undefined;
  /** Défini par un essai : la lecture des facteurs échoue. */
  panneFacteurs: Error | undefined;

  constructor(private readonly donnees: DonneesPresences = {}) {
    this.facteurs = [...(donnees.facteurs ?? [])];
    this.parametres = donnees.parametres ?? { strategie: "correction-ecarts", fenetreJours: 28, minimumObservations: 5, version: 0 };
    this.parametresPopularite = donnees.parametresPopularite ?? { strategie: "parts-observees", fenetreJours: 365, ecartSaisonJours: 45,
      minimumObservations: 5, version: 0 };
    this.parametresQuantites = donnees.parametresQuantites ?? { strategie: "consommation-observee", fenetreJours: 56,
      minimumObservations: 5, deduireSurplus: false, version: 0 };
  }

  /** Une autre personne enregistre les paramètres : la version lue par l'écran devient dépassée. */
  remplacerAilleurs(parametres: ParametresPrevision): void {
    this.parametres = parametres;
  }

  prevoir(periode: PeriodeSite): Promise<PrevisionPresences> {
    this.periodes.push(periode);
    if (this.donnees.panne !== undefined) return Promise.reject(this.donnees.panne);
    return Promise.resolve(this.donnees.prevision ?? { strategie: this.parametres.strategie, version: this.parametres.version,
      typesRepasDesignes: false, lignes: [] });
  }

  listerTypes(): Promise<TypesPrevision> {
    return Promise.resolve(this.donnees.types ?? { repas: [], travaux: [], evenements: [] });
  }

  saisirPresence(saisie: SaisiePresence): Promise<void> {
    return this.executer(() => {
      refuser([
        ...this.siteRefuse("prevision.presence.site-inconnu"),
        ...(saisie.jour === "" ? [{ champ: "jour", code: "prevision.presence.jour-requis" }] : []),
        ...(saisie.typeRepasId === "" ? [{ champ: "typeRepasId", code: "prevision.presence.type-repas-inconnu" }] : []),
        ...(entier(saisie.nombre, 0, 100_000) ? [] : [{ champ: "nombre", code: "prevision.presence.nombre-invalide" }]),
      ]);
      this.presences.push(saisie);
    });
  }

  listerFacteurs(periode: PeriodeSite): Promise<readonly Facteur[]> {
    if (this.panneFacteurs !== undefined) return Promise.reject(this.panneFacteurs);
    return Promise.resolve(this.facteurs.filter((facteur) => facteur.siteId === periode.siteId && facteur.du <= periode.au
      && facteur.au >= periode.du));
  }

  declarerFacteur(nouveau: NouveauFacteur): Promise<string> {
    return this.executer(() => {
      refuser([
        ...this.siteRefuse("prevision.facteur.site-inconnu"),
        ...(nouveau.typeId === "" ? [{ champ: "typeId", code: "prevision.facteur.type-inconnu" }] : []),
        ...(nouveau.du === "" ? [{ champ: "du", code: "prevision.facteur.du-requis" }] : []),
        ...(nouveau.au === "" ? [{ champ: "au", code: "prevision.facteur.au-requis" }] : []),
        ...(entier(nouveau.effetPourcentage, -100, 200) ? [] : [{ champ: "effetPourcentage", code: "prevision.facteur.effet-invalide" }]),
        ...(nouveau.description.trim().length >= 2 ? [] : [{ champ: "description", code: "prevision.facteur.description-invalide" }]),
      ]);
      this.compteur += 1;
      const id = `f-${String(this.compteur)}`;
      this.facteurs.push({ id, siteId: nouveau.siteId, nature: nouveau.nature as NatureFacteur, typeId: nouveau.typeId, du: nouveau.du,
        au: nouveau.au, effetPourcentage: Number(nouveau.effetPourcentage), description: nouveau.description.trim() });
      return id;
    });
  }

  retirerFacteur(id: string): Promise<void> {
    return this.executer(() => {
      if (!this.facteurs.some((facteur) => facteur.id === id)) throw new ErreurApi(404, "prevision.facteur.introuvable");
      this.facteurs = this.facteurs.filter((facteur) => facteur.id !== id);
    });
  }

  lireParametres(): Promise<ParametresPrevision> {
    if (this.panneParametres !== undefined) return Promise.reject(this.panneParametres);
    return Promise.resolve(this.parametres);
  }

  remplacerParametres(reglage: ReglagePrevision, version: number): Promise<void> {
    return this.executer(() => {
      refuser([
        ...(STRATEGIES.includes(reglage.strategie) ? [] : [{ champ: "strategie", code: "prevision.parametres.strategie-inconnue" }]),
        ...(entier(reglage.fenetreJours, 7, 90) ? [] : [{ champ: "fenetreJours", code: "prevision.parametres.fenetre-invalide" }]),
        ...(entier(reglage.minimumObservations, 1, 60) ? []
          : [{ champ: "minimumObservations", code: "prevision.parametres.minimum-invalide" }]),
      ]);
      if (version !== this.parametres.version) {
        throw new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Bruno Gagnon", modifieLe: "2026-11-27T14:03:00Z" });
      }
      this.parametres = { strategie: reglage.strategie, fenetreJours: Number(reglage.fenetreJours),
        minimumObservations: Number(reglage.minimumObservations), version: version + 1 };
    });
  }

  /** Une autre personne enregistre les paramètres de la popularité : la version lue par l'écran devient dépassée. */
  remplacerPopulariteAilleurs(parametres: ParametresPopularite): void {
    this.parametresPopularite = parametres;
  }

  lirePopularite(demande: DemandePopularite): Promise<PopulariteSite> {
    this.demandesPopularite.push(demande);
    if (this.pannePopularite !== undefined) return Promise.reject(this.pannePopularite);
    return Promise.resolve(this.donnees.popularite?.(demande) ?? POPULARITE_VIERGE);
  }

  lireParametresPopularite(): Promise<ParametresPopularite> {
    if (this.panneParametres !== undefined) return Promise.reject(this.panneParametres);
    return Promise.resolve(this.parametresPopularite);
  }

  remplacerParametresPopularite(reglage: ReglagePopularite, version: number): Promise<void> {
    return this.executer(() => {
      refuser([
        ...(STRATEGIES_POPULARITE.includes(reglage.strategie) ? []
          : [{ champ: "strategie", code: "prevision.popularite.parametres.strategie-inconnue" }]),
        ...(entier(reglage.fenetreJours, 28, 730) ? [] : [{ champ: "fenetreJours", code: "prevision.popularite.parametres.fenetre-invalide" }]),
        ...(entier(reglage.ecartSaisonJours, 7, 91) ? []
          : [{ champ: "ecartSaisonJours", code: "prevision.popularite.parametres.ecart-saison-invalide" }]),
        ...(entier(reglage.minimumObservations, 1, 60) ? []
          : [{ champ: "minimumObservations", code: "prevision.popularite.parametres.minimum-invalide" }]),
      ]);
      if (version !== this.parametresPopularite.version) {
        throw new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Bruno Gagnon", modifieLe: "2026-11-27T14:03:00Z" });
      }
      this.parametresPopularite = { strategie: reglage.strategie, fenetreJours: Number(reglage.fenetreJours),
        ecartSaisonJours: Number(reglage.ecartSaisonJours), minimumObservations: Number(reglage.minimumObservations), version: version + 1 };
    });
  }

  /** Une autre personne enregistre les paramètres des quantités : la version lue par l'écran devient dépassée. */
  remplacerQuantitesAilleurs(parametres: ParametresQuantites): void {
    this.parametresQuantites = parametres;
  }

  lireQuantites(demande: DemandeQuantites): Promise<QuantitesRepas> {
    this.demandesQuantites.push(demande);
    if (this.panneQuantites !== undefined) return Promise.reject(this.panneQuantites);
    return Promise.resolve(this.donnees.quantites?.(demande) ?? quantitesVides(demande));
  }

  lireParametresQuantites(): Promise<ParametresQuantites> {
    if (this.panneParametres !== undefined) return Promise.reject(this.panneParametres);
    return Promise.resolve(this.parametresQuantites);
  }

  remplacerParametresQuantites(reglage: ReglageQuantites, version: number): Promise<void> {
    return this.executer(() => {
      refuser([
        ...(STRATEGIES_QUANTITES.includes(reglage.strategie) ? []
          : [{ champ: "strategie", code: "prevision.quantites.parametres.strategie-inconnue" }]),
        ...(entier(reglage.fenetreJours, 7, 365) ? [] : [{ champ: "fenetreJours", code: "prevision.quantites.parametres.fenetre-invalide" }]),
        ...(entier(reglage.minimumObservations, 1, 60) ? []
          : [{ champ: "minimumObservations", code: "prevision.quantites.parametres.minimum-invalide" }]),
        ...(reglage.deduireSurplus === "" ? [{ champ: "deduireSurplus", code: "prevision.quantites.parametres.deduction-absente" }] : []),
      ]);
      if (version !== this.parametresQuantites.version) {
        throw new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Bruno Gagnon", modifieLe: "2026-11-27T14:03:00Z" });
      }
      this.parametresQuantites = { strategie: reglage.strategie, fenetreJours: Number(reglage.fenetreJours),
        minimumObservations: Number(reglage.minimumObservations), deduireSurplus: reglage.deduireSurplus === "oui", version: version + 1 };
    });
  }

  private siteRefuse(code: string): readonly { readonly champ: string; readonly code: string }[] {
    return this.donnees.siteFerme === true ? [{ champ: "siteId", code }] : [];
  }

  private executer<T>(action: () => T): Promise<T> {
    try {
      return Promise.resolve(action());
    } catch (erreur) {
      return Promise.reject(erreur instanceof Error ? erreur : new Error(String(erreur)));
    }
  }
}
