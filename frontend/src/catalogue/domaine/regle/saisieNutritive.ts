import type { BaseNutritive, ValeursNutritives } from "../modele/Denree";

/** Valeurs de départ du formulaire des valeurs nutritives : celles déclarées, sinon une base de 100 g sans portion ni source. */
export interface SaisieNutritiveInitiale {
  readonly base: BaseNutritive;
  readonly portion: string;
  readonly portionUniteId: string;
  readonly source: string;
}

export function saisieNutritiveInitiale(valeurs: ValeursNutritives | null): SaisieNutritiveInitiale {
  if (valeurs === null) return { base: "CENT_GRAMMES", portion: "", portionUniteId: "", source: "" };
  const portion = valeurs.portion;
  return { base: valeurs.base, portion: portion === null ? "" : String(portion.valeur),
    portionUniteId: portion === null ? "" : portion.uniteId, source: valeurs.source ?? "" };
}
