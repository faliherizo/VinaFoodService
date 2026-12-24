import type { Substitutions } from "./Recette";

/** Site d'exploitation de la portée de `cout.lire` : ses fournisseurs fixent le prix des ingrédients (EF-10). */
export interface SiteCout {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

/** Intervalle du coût par portion (EF-12), fixé par les bornes du type de plat. */
export type IntervalleCout = "MOINS_CHER" | "NEUTRE" | "PLUS_CHER";

/** Pourquoi un ingrédient n'est pas chiffré : aucune offre au site, ou unité inconvertible. */
export type CauseSansCout = "SANS_PRIX" | "SANS_CONVERSION";

/** Ligne chiffrée (ou non) d'une recette, avec le fournisseur retenu : le calcul est expliqué (ADR 0104). */
export interface LigneCoutRecette {
  readonly rang: number;
  /** `null` : le catalogue ne connaît plus la denrée. */
  readonly denree: string | null;
  readonly cout: number | null;
  readonly cause: CauseSansCout | null;
  /** `null` : aucune offre retenue. */
  readonly fournisseur: string | null;
}

/**
 * Coût d'une recette au site, aux prix du jour, dans la devise de tenue du tenant (code ISO 4217, VF-44) ; partiel, `cout` est un
 * minimum et l'intervalle est `null`.
 */
export interface CoutRecette {
  readonly recetteId: string;
  readonly portions: number;
  readonly cout: number;
  readonly coutParPortion: number;
  readonly estPartiel: boolean;
  readonly devise: string;
  /** `null` : coût partiel, ou type de plat sans bornes. */
  readonly intervalle: IntervalleCout | null;
  readonly lignes: readonly LigneCoutRecette[];
}

/** Coût d'une version, de sa variante (EF-02) et du lot des portions à produire (EF-05). */
export interface CoutVersion {
  readonly cout: CoutRecette;
  readonly lotPortions: number;
  readonly lotCout: number;
}

/** Ce qui détermine le coût d'une version : le site, les portions à produire (absentes : celles de base), les composantes choisies. */
export interface DemandeCoutVersion {
  readonly siteId: string;
  readonly portions: number | null;
  readonly substitutions: Substitutions;
}
