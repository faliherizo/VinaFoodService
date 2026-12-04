import { describe, expect, it } from "vitest";
import type { Reference } from "../modele/Recette";
import { allergenesDe, libelleReference, optionsParmi, optionsReferences } from "./references";

const KG: Reference = { id: "u-kg", code: "KG", libelles: { "fr-CA": "kilogramme", "en-CA": "kilogram" }, estEnVigueur: true };
const LIVRE: Reference = { id: "u-lb", code: "LB", libelles: { "fr-CA": "livre" }, estEnVigueur: false };
const LAIT: Reference = { id: "a-lait", code: "LAIT", libelles: { "fr-CA": "Lait" }, estEnVigueur: true };
const NOIX: Reference = { id: "a-noix", code: "NOIX", libelles: { "fr-CA": "Noix" }, estEnVigueur: true };

describe("libelleReference", () => {
  it("rend le libellé de la langue demandée", () => {
    // Act
    const libelle = libelleReference([KG], "u-kg", "en-CA");

    // Assert
    expect(libelle).toBe("kilogram");
  });

  it("rend l'identifiant d'une valeur absente de la liste lue", () => {
    // Act
    const libelle = libelleReference([KG], "u-inconnue", "fr-CA");

    // Assert
    expect(libelle).toBe("u-inconnue");
  });
});

describe("optionsReferences", () => {
  it("ne propose que les valeurs en vigueur", () => {
    // Act
    const options = optionsReferences([KG, LIVRE], "fr-CA");

    // Assert
    expect(options).toEqual([{ valeur: "u-kg", libelle: "kilogramme" }]);
  });

  it("garde une valeur retirée déjà choisie", () => {
    // Act
    const options = optionsReferences([KG, LIVRE], "fr-CA", ["u-lb"]);

    // Assert
    expect(options.map((option) => option.libelle)).toEqual(["kilogramme", "livre"]);
  });
});

describe("optionsParmi", () => {
  it("limite les options aux unités admises, dans l'ordre du référentiel, et nomme une unité inconnue par son identifiant", () => {
    // Act
    const options = optionsParmi([KG, LIVRE], ["u-x", "u-lb", "u-kg"], "fr-CA");

    // Assert
    expect(options).toEqual([{ valeur: "u-kg", libelle: "kilogramme" }, { valeur: "u-lb", libelle: "livre" }, { valeur: "u-x", libelle: "u-x" }]);
  });
});

describe("allergenesDe", () => {
  it("rend les libellés des allergènes d'une présence donnée", () => {
    // Arrange
    const allergenes = [{ allergeneId: "a-lait", presence: "CONTIENT" as const }, { allergeneId: "a-noix", presence: "TRACES" as const }];

    // Act
    const traces = allergenesDe(allergenes, "TRACES", [LAIT, NOIX], "fr-CA");

    // Assert
    expect(traces).toEqual(["Noix"]);
  });
});
