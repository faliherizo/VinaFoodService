import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { NutritionGateway } from "../../application/port/NutritionGateway";
import type { NutritionVersion, ParametresNutrition } from "../../domaine/modele/Nutrition";
import type { Substitutions } from "../../domaine/modele/Recette";
import type { NutritionVersionDto, ParametresNutritionDto } from "../dto/NutritionDto";
import { versNutrition, versParametresNutrition } from "../mappeur/mappeurNutrition";
import { versParametresSubstitution } from "../mappeur/mappeurRecette";

const PARAMETRES = "/api/v1/recette/nutrition/parametres";

/** Valeur nutritive des recettes sur l'API (VF-05b). */
export class NutritionGatewayHttp implements NutritionGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireParametres(): Promise<ParametresNutrition> {
    return versParametresNutrition(await this.http.lire<ParametresNutritionDto>(PARAMETRES));
  }

  async designerUniteMasse(uniteMasseId: string, version: number): Promise<void> {
    await this.http.remplacer<unknown>(PARAMETRES, { uniteMasseId }, version);
  }

  async lireNutrition(id: string, numero: number, substitutions: Substitutions): Promise<NutritionVersion> {
    const parametres = new URLSearchParams();
    versParametresSubstitution(substitutions).forEach((choix) => { parametres.append("substitution", choix); });
    const chemin = `/api/v1/recette/recettes/${encodeURIComponent(id)}/versions/${String(numero)}/nutrition`;
    const texte = parametres.toString();
    return versNutrition(await this.http.lire<NutritionVersionDto>(texte === "" ? chemin : `${chemin}?${texte}`));
  }
}
