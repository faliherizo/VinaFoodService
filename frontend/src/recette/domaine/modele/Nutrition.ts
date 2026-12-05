/** Unité « gramme » du tenant (absente tant qu'aucune) et version des paramètres, à renvoyer en `If-Match` (ADR 0040). */
export interface ParametresNutrition {
  readonly uniteMasseId: string | null;
  readonly version: number;
}

/** Unité dans laquelle l'étiquette exprime un nutriment. */
export type UniteNutritive = "KCAL" | "G" | "MG";

/** Un nutriment par portion : valeur au millième, valeur arrondie de l'étiquette, % de la valeur quotidienne s'il en a un. */
export interface NutrimentRecette {
  readonly nutriment: string;
  readonly unite: UniteNutritive;
  readonly parPortion: number;
  readonly arrondie: number;
  readonly pourcentageValeurQuotidienne: number | null;
  readonly estComplet: boolean;
  /** Denrées dont l'apport manque : le nutriment n'est jamais compté à 0 (ADR 0118). */
  readonly denreesManquantes: readonly string[];
}

/** Pourquoi un ingrédient n'entre pas dans la valeur nutritive. */
export type CauseExclusion = "VALEURS_ABSENTES" | "MASSE_INCONNUE";

export interface IngredientExclu {
  readonly rang: number;
  readonly nom: string;
  readonly cause: CauseExclusion;
}

/** Valeur nutritive par portion d'une version, variante comprise (VF-05b) ; sans unité « gramme », aucun nutriment. */
export interface NutritionVersion {
  readonly uniteMasseDesignee: boolean;
  readonly portionsBase: number;
  /** Norme d'arrondi de l'étiquette (ex. `SANTE_CANADA`). */
  readonly arrondi: string;
  /** Norme des valeurs quotidiennes (ex. `SANTE_CANADA`). */
  readonly valeursQuotidiennes: string;
  readonly nutriments: readonly NutrimentRecette[];
  readonly exclus: readonly IngredientExclu[];
}
