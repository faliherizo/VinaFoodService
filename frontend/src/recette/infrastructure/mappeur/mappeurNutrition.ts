import type { CauseExclusion, NutritionVersion, ParametresNutrition, UniteNutritive } from "../../domaine/modele/Nutrition";
import type { NutritionVersionDto, ParametresNutritionDto } from "../dto/NutritionDto";

export function versParametresNutrition(dto: ParametresNutritionDto): ParametresNutrition {
  return { uniteMasseId: dto.uniteMasseId, version: dto.version };
}

/** Les unités et les causes sont celles du contrat (OpenAPI) : elles passent telles quelles. */
export function versNutrition(dto: NutritionVersionDto): NutritionVersion {
  return { uniteMasseDesignee: dto.uniteMasseDesignee, portionsBase: dto.portionsBase, arrondi: dto.arrondi,
    valeursQuotidiennes: dto.valeursQuotidiennes,
    nutriments: dto.nutriments.map((nutriment) => ({ ...nutriment, unite: nutriment.unite as UniteNutritive })),
    exclus: dto.exclus.map((exclu) => ({ ...exclu, cause: exclu.cause as CauseExclusion })) };
}
