import type { TypePrevision } from "./Prevision";

/** Critère d'une popularité, publié comme facteur (ADR 0104) ; `retenu` dit s'il a filtré les observations. */
export type SourcePopularite = "AUTRES_CHOIX" | "SITE" | "SAISON" | "CONTINGENT" | "CEDULE" | "HISTORIQUE" | "OBSERVATIONS"
  | "EXCLUSIONS";

/** Facteur d'une popularité : sa source, s'il a été retenu ou relâché, et ses valeurs (identifiants, noms, dates, nombre). */
export interface FacteurPopularite {
  readonly source: SourcePopularite;
  readonly retenu: boolean;
  readonly valeurs: readonly string[];
}

/** Part prévue d'un type de plat parmi les choix offerts ensemble, en pourcentage, et son intervalle. */
export interface PartPopularite {
  readonly typePlatId: string;
  readonly pourcentage: number;
  readonly minimum: number;
  readonly maximum: number;
}

/** Popularité relative d'un repas (EF-23) : non estimée faute d'observations, même après repli (parts vides). */
export interface Popularite {
  readonly jour: string;
  readonly typeRepasId: string;
  readonly typesPlat: readonly string[];
  readonly strategie: string;
  readonly estimee: boolean;
  readonly repli: boolean;
  readonly observations: number;
  readonly parts: readonly PartPopularite[];
  readonly facteurs: readonly FacteurPopularite[];
}

/** Ensemble de types de plat offerts ensemble, observé tant de fois dans la fenêtre. */
export interface ConfigurationObservee {
  readonly typesPlat: readonly string[];
  readonly observations: number;
}

/** Réponse de la popularité d'un repas d'un site : types de plat désignés, configurations observées, popularité éventuelle. */
export interface PopulariteSite {
  readonly strategie: string;
  readonly version: number;
  readonly typesPlatDesignes: boolean;
  readonly typesPlat: readonly TypePrevision[];
  readonly configurations: readonly ConfigurationObservee[];
  readonly popularite: Popularite | null;
}

/** Demande : site, repas, jour de référence ; `typesPlat` vide : la configuration la plus observée. */
export interface DemandePopularite {
  readonly siteId: string;
  readonly typeRepasId: string;
  readonly jour: string;
  readonly typesPlat: readonly string[];
}

/** Paramètres de la popularité du tenant et leur version (ADR 0040). */
export interface ParametresPopularite {
  readonly strategie: string;
  readonly fenetreJours: number;
  readonly ecartSaisonJours: number;
  readonly minimumObservations: number;
  readonly version: number;
}

/** Saisie des paramètres ; les nombres restent des textes jusqu'à l'envoi (le serveur juge les bornes). */
export interface ReglagePopularite {
  readonly strategie: string;
  readonly fenetreJours: string;
  readonly ecartSaisonJours: string;
  readonly minimumObservations: string;
}
