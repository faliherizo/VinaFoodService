import { describe, expect, it } from "vitest";
import type { IngredientVersion, VersionRecette } from "../modele/Recette";
import { choisirComposante } from "./substitutions";

const LIGNE: IngredientVersion = { rang: 1, denreeId: "d-poulet", code: "P", nom: "Poulet", categorieId: "c", quantite: 1.5, uniteId: "u",
  precision: null, quantiteAProduire: 1.5, enUnitePrincipale: null, conversionAbsente: false,
  composantes: [{ denreeId: "d-poulet", code: "P", nom: "Poulet", quantite: { valeur: 1.5, uniteId: "u" }, allergenes: [], estPrevue: true,
    estRetenue: true }, { denreeId: "d-tofu", code: "T", nom: "Tofu", quantite: { valeur: 1.2, uniteId: "u" }, allergenes: [],
    estPrevue: false, estRetenue: false }] };
const VERSION = { ingredients: [LIGNE, { ...LIGNE, rang: 3 }] } as unknown as VersionRecette;

describe("choisirComposante (EF-02)", () => {
  it("retient le substitut choisi à son rang, sans toucher aux autres choix", () => {
    // Act
    const choix = choisirComposante(VERSION, { 3: "d-tofu" }, 1, "d-tofu");

    // Assert
    expect(choix).toEqual({ 1: "d-tofu", 3: "d-tofu" });
  });

  it("retire le rang quand la denrée prévue est choisie", () => {
    // Act
    const choix = choisirComposante(VERSION, { 1: "d-tofu", 3: "d-tofu" }, 1, "d-poulet");

    // Assert
    expect(choix).toEqual({ 3: "d-tofu" });
  });

  it("retient le choix tant que la version n'est pas lue", () => {
    // Act
    const choix = choisirComposante(undefined, {}, 1, "d-poulet");

    // Assert
    expect(choix).toEqual({ 1: "d-poulet" });
  });
});
