import type { FacteurExplicatif } from "./Prevision";

/** Facteur d'une quantité recommandée (ADR 0104), dans l'ordre du calcul. */
export type SourceQuantite = "FREQUENTATION" | "POPULARITE" | "CONSOMMATION" | "SURPLUS" | "EXCLUSIONS";

/**
 * Facteur d'une quantité : retenu ou non par le calcul, sa valeur (personnes, pourcentage, portions par convive ou portions en
 * surplus), son effet en portions et les services observés qui le fondent. La somme des effets est la quantité.
 */
export interface FacteurQuantite {
  readonly source: SourceQuantite;
  readonly retenu: boolean;
  readonly valeur: number;
  readonly effet: number;
  readonly observations: number;
}

/** Quantité recommandée d'un mets en portions entières (EF-25), son intervalle, la part du mets (%) et ses facteurs (EF-64). */
export interface QuantiteRecommandee {
  readonly portions: number;
  readonly minimum: number;
  readonly maximum: number;
  readonly part: number;
  readonly strategie: string;
  readonly repli: boolean;
  readonly facteurs: readonly FacteurQuantite[];
}

/** Un mets du repas : connu du bottin (nom) ou non, au menu approuvé ou demandé, et sa quantité s'il y en a une. */
export interface MetsRecommande {
  readonly recetteId: string;
  readonly nom: string | null;
  readonly typePlatId: string | null;
  readonly auMenu: boolean;
  readonly quantite: QuantiteRecommandee | null;
}

/** Présences prévues du repas, base des quantités (VF-16). */
export interface FrequentationRepas {
  readonly prevision: number;
  readonly minimum: number;
  readonly maximum: number;
  readonly strategie: string;
  readonly repli: boolean;
  readonly facteurs: readonly FacteurExplicatif[];
}

/** Quantités recommandées des mets d'un repas, par la stratégie du tenant et sa version. */
export interface QuantitesRepas {
  readonly strategie: string;
  readonly version: number;
  readonly deduireSurplus: boolean;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly menuPublie: boolean;
  readonly frequentation: FrequentationRepas | null;
  readonly mets: readonly MetsRecommande[];
}

/** Demande : site, repas et jour ; mets à ajouter à ceux du menu approuvé (aucun : ceux du menu). */
export interface DemandeQuantites {
  readonly siteId: string;
  readonly typeRepasId: string;
  readonly jour: string;
  readonly recettes: readonly string[];
}

/** Paramètres des quantités du tenant et leur version (ADR 0040). */
export interface ParametresQuantites {
  readonly strategie: string;
  readonly fenetreJours: number;
  readonly minimumObservations: number;
  readonly deduireSurplus: boolean;
  readonly version: number;
}

/** Saisie des paramètres ; les nombres restent des textes jusqu'à l'envoi (le serveur juge les bornes). */
export interface ReglageQuantites {
  readonly strategie: string;
  readonly fenetreJours: string;
  readonly minimumObservations: string;
  readonly deduireSurplus: string;
}
