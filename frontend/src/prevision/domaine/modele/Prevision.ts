/** Type de repas, de travaux ou d'événement : valeur d'un catalogue que le tenant a désigné (ADR 0005). */
export interface TypePrevision {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly estEnVigueur: boolean;
}

/** Types désignés pour chaque rôle de la prévision ; une liste vide quand le rôle n'est pas désigné. */
export interface TypesPrevision {
  readonly repas: readonly TypePrevision[];
  readonly travaux: readonly TypePrevision[];
  readonly evenements: readonly TypePrevision[];
}

/** Source d'un facteur explicatif (ADR 0104). */
export type SourceFacteur = "CEDULES" | "HISTORIQUE" | "TRAVAUX" | "EVENEMENT" | "EXCLUSIONS";

/** Facteur d'une prévision : sa source, son type éventuel, sa valeur et son effet en personnes. */
export interface FacteurExplicatif {
  readonly source: SourceFacteur;
  readonly typeId: string | null;
  readonly detail: string;
  readonly valeur: number;
  readonly effet: number;
}

/** Prévision d'un repas d'un jour, expliquée ; `reel` et `ecart` restent `null` tant que le réel n'est pas saisi. */
export interface LignePrevision {
  readonly jour: string;
  readonly typeRepasId: string;
  readonly prevu: number;
  readonly prevision: number;
  readonly minimum: number;
  readonly maximum: number;
  readonly reel: number | null;
  readonly ecart: number | null;
  readonly strategie: string;
  readonly repli: boolean;
  readonly facteurs: readonly FacteurExplicatif[];
}

/** Prévision d'un site sur une période, par la stratégie du tenant et sa version. */
export interface PrevisionPresences {
  readonly strategie: string;
  readonly version: number;
  readonly typesRepasDesignes: boolean;
  readonly lignes: readonly LignePrevision[];
}

export type NatureFacteur = "TRAVAUX" | "EVENEMENT";

/** Facteur déclaré sur un site pour une période incluse. */
export interface Facteur {
  readonly id: string;
  readonly siteId: string;
  readonly nature: NatureFacteur;
  readonly typeId: string;
  readonly du: string;
  readonly au: string;
  readonly effetPourcentage: number;
  readonly description: string;
}

/** Paramètres de prévision du tenant et leur version (ADR 0040). */
export interface ParametresPrevision {
  readonly strategie: string;
  readonly fenetreJours: number;
  readonly minimumObservations: number;
  readonly version: number;
}

/** Site, jour et période consultés. */
export interface PeriodeSite {
  readonly siteId: string;
  readonly du: string;
  readonly au: string;
}

/** Saisie du réel d'un repas ; le nombre reste un texte : le serveur seul le juge. */
export interface SaisiePresence {
  readonly siteId: string;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly nombre: string;
}

/** Saisie d'un facteur ; les nombres restent des textes jusqu'à l'envoi. */
export interface NouveauFacteur {
  readonly siteId: string;
  readonly nature: string;
  readonly typeId: string;
  readonly du: string;
  readonly au: string;
  readonly effetPourcentage: string;
  readonly description: string;
}

/** Saisie des paramètres de prévision. */
export interface ReglagePrevision {
  readonly strategie: string;
  readonly fenetreJours: string;
  readonly minimumObservations: string;
}
