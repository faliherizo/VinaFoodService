/** Réponses de l'API de la valeur nutritive (VF-05b) telles que reçues. */
export interface ParametresNutritionDto {
  readonly uniteMasseId: string | null;
  readonly version: number;
}

export interface NutrimentRecetteDto {
  readonly nutriment: string;
  readonly unite: string;
  readonly parPortion: number;
  readonly arrondie: number;
  readonly pourcentageValeurQuotidienne: number | null;
  readonly estComplet: boolean;
  readonly denreesManquantes: readonly string[];
}

export interface IngredientExcluDto {
  readonly rang: number;
  readonly nom: string;
  readonly cause: string;
}

export interface NutritionVersionDto {
  readonly uniteMasseDesignee: boolean;
  readonly portionsBase: number;
  readonly arrondi: string;
  readonly valeursQuotidiennes: string;
  readonly nutriments: readonly NutrimentRecetteDto[];
  readonly exclus: readonly IngredientExcluDto[];
}
