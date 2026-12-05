import type { NutritionVersion, ParametresNutrition } from "../../domaine/modele/Nutrition";
import type { Substitutions } from "../../domaine/modele/Recette";

/** Valeur nutritive des recettes (VF-05b, EF-30, EF-02 ; ADR 0118). */
export interface NutritionGateway {
  lireParametres(): Promise<ParametresNutrition>;
  /** Désigne l'unité qui vaut un gramme sur la version lue (`If-Match`) ; recette.approuver sur tout le tenant. */
  designerUniteMasse(uniteMasseId: string, version: number): Promise<void>;
  /** Valeur par portion d'une version ; les composantes choisies (EF-02) la calculent sur la variante, sans créer de recette. */
  lireNutrition(id: string, numero: number, substitutions: Substitutions): Promise<NutritionVersion>;
}
