import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { NutritionGatewayHttp } from "./NutritionGatewayHttp";

const PARAMETRES = "/api/v1/recette/nutrition/parametres";
const NUTRITION = "/api/v1/recette/recettes/r%2F1/versions/2/nutrition";
const REPONSE = { uniteMasseDesignee: true, portionsBase: 10, arrondi: "SANTE_CANADA", valeursQuotidiennes: "SANTE_CANADA",
  nutriments: [{ nutriment: "ENERGIE", unite: "KCAL", parPortion: 206, arrondie: 210, pourcentageValeurQuotidienne: null, estComplet: false,
    denreesManquantes: ["Farine"] }],
  exclus: [{ rang: 3, nom: "Farine", cause: "VALEURS_ABSENTES" }] };

describe("NutritionGatewayHttp", () => {
  it("lit l'unité « gramme » et la version des paramètres", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [PARAMETRES]: () => ({ uniteMasseId: null, version: 0 }) });

    // Act
    const parametres = await new NutritionGatewayHttp(http).lireParametres();

    // Assert
    expect(parametres).toEqual({ uniteMasseId: null, version: 0 });
  });

  it("désigne l'unité sur la version lue", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`PUT ${PARAMETRES}`]: () => undefined });

    // Act
    await new NutritionGatewayHttp(http).designerUniteMasse("u-g", 3);

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${PARAMETRES}`, corps: { uniteMasseId: "u-g" }, version: 3 }]);
  });

  it("lit la valeur nutritive telle que prévue", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [NUTRITION]: () => REPONSE });

    // Act
    const nutrition = await new NutritionGatewayHttp(http).lireNutrition("r/1", 2, {});

    // Assert
    expect(nutrition).toEqual(REPONSE);
  });

  it("lit la valeur nutritive de la variante choisie", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${NUTRITION}?substitution=1%3Ad-tofu`]: () => REPONSE });

    // Act
    const nutrition = await new NutritionGatewayHttp(http).lireNutrition("r/1", 2, { 1: "d-tofu" });

    // Assert
    expect(nutrition.exclus[0]?.cause).toBe("VALEURS_ABSENTES");
  });
});
