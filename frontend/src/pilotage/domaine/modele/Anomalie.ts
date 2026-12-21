import type { FacteurAlerte, GraviteAlerte } from "./Alerte";
import type { SitePilotage } from "./Rapport";

/** Types d'anomalie du catalogue (EF-63, ADR 0155) : chacun a son seuil, sa fenêtre et son activation, données du tenant. */
export type TypeAnomalie = "CORRECTIONS_REPETEES" | "ECART_HORS_NORME" | "SAISIE_INCOHERENTE" | "MODIFICATION_TARDIVE"
  | "SERVI_SUPERIEUR_PRODUIT" | "PERTE_SUPERIEURE_STOCK" | "RECEPTION_SUPERIEURE_COMMANDE" | "PRIX_RECU_HORS_INTERVALLE"
  | "PRIX_FACTURE_HORS_CONVENU" | "MODIFICATION_APRES_CLOTURE";

/** État d'une anomalie pour le tenant : à examiner tant que personne ne l'a traitée ; le dernier traitement fait l'état. */
export type EtatAnomalie = "A_EXAMINER" | "PRISE_EN_CHARGE" | "JUSTIFIEE" | "EXCLUE";

/** Décision d'un traitement (ajout seul) ; justifier ou exclure exige un motif. */
export type DecisionAnomalie = Exclude<EtatAnomalie, "A_EXAMINER">;

/** Écran où corriger la donnée d'une anomalie. */
export type EcranAnomalie = "PRESENCES" | "PRODUCTION" | "INVENTAIRE" | "PERTES" | "RECEPTIONS" | "PRIX_FACTURES";

/** Anomalie détectée à la lecture : sa donnée, son site, son jour, sa gravité, ses facteurs (ADR 0104) et ce qu'elle peut fausser. */
export interface Anomalie {
  readonly cle: string;
  readonly type: TypeAnomalie;
  readonly gravite: GraviteAlerte;
  readonly etat: EtatAnomalie;
  readonly siteId: string;
  readonly nomSite: string;
  /** Clé de la donnée saisie, celle de ses traces au journal des saisies. */
  readonly cleObjet: string;
  readonly nomObjet: string;
  readonly jour: string;
  readonly facteurs: readonly FacteurAlerte[];
  readonly faussees: readonly string[];
  readonly ecran: EcranAnomalie;
}

/** Page d'anomalies, premier jour examiné, anomalies à examiner, sites lisibles, détecteurs indisponibles (annoncés). */
export interface PageAnomalies {
  readonly anomalies: readonly Anomalie[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
  readonly depuis: string;
  readonly aExaminer: number;
  readonly sites: readonly SitePilotage[];
  readonly indisponibles: readonly string[];
}

/** Filtres de la liste ; chaîne vide : tous (l'état vide ne montre que les anomalies ouvertes, depuis vide : 14 jours). */
export interface FiltresAnomalies {
  readonly siteId: string;
  readonly type: string;
  readonly etat: string;
  readonly depuis: string;
}

/** Traitement d'une anomalie : décision et motif (exigé pour justifier ou exclure). */
export interface TraitementAnomalie {
  readonly cle: string;
  readonly siteId: string;
  readonly decision: DecisionAnomalie;
  readonly motif: string;
}

/**
 * Unité d'un seuil ou d'une fenêtre d'anomalie ; MONTANT : tolérance en montant d'une ligne de facture (VF-60), second réglage du prix
 * facturé ; SANS_OBJET : non réglable (le type n'a pas de fenêtre).
 */
export type UniteReglageAnomalie = "JOURS" | "PORTIONS" | "POURCENTAGE" | "CORRECTIONS" | "HEURES" | "DIXIEMES" | "PORTIONS_PAR_CONVIVE"
  | "MONTANT" | "SANS_OBJET";

/** Valeur réglée d'un seuil ou d'une fenêtre, son unité et ses bornes. */
export interface BorneAnomalie {
  readonly valeur: number;
  readonly unite: UniteReglageAnomalie;
  readonly minimum: number;
  readonly maximum: number;
  readonly parDefaut: number;
}

/** Réglage d'un type d'anomalie (VF-39 ; EF-63) : activation, seuil et fenêtre, données du tenant. */
export interface ReglageAnomalie {
  readonly type: TypeAnomalie;
  readonly actif: boolean;
  readonly seuil: BorneAnomalie;
  readonly fenetre: BorneAnomalie;
}

/** Paramètres de la détection d'anomalies du tenant et leur version (If-Match). */
export interface ParametresAnomalies {
  readonly reglages: readonly ReglageAnomalie[];
  readonly version: number;
}

/** Saisie des paramètres : les nombres tels que tapés, contrôlés par le serveur ; fenêtre vide pour un type sans fenêtre. */
export interface SaisieParametresAnomalies {
  readonly reglages: readonly { readonly type: TypeAnomalie; readonly actif: boolean; readonly seuil: string; readonly fenetre: string }[];
}
