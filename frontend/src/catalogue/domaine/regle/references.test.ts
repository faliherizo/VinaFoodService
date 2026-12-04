import { describe, expect, it } from "vitest";
import type { Reference } from "../modele/Denree";
import { allergenesDe, choixPossibles, libelleReference, nomFournisseur, optionsReferences } from "./references";

const KG: Reference = { id: "u-kg", code: "KG", libelles: { "fr-CA": "kg", "en-CA": "kg (en)" }, estEnVigueur: true };
const LIVRE: Reference = { id: "u-lb", code: "LB", libelles: { "fr-CA": "livre" }, estEnVigueur: false };

describe("références du catalogue", () => {
  it("nomme une valeur dans la langue, sinon en français, sinon par son identifiant", () => {
    // Act
    const libelles = [libelleReference([KG, LIVRE], "u-kg", "en-CA"), libelleReference([KG, LIVRE], "u-lb", "en-CA"),
      libelleReference([KG], "inconnue", "fr-CA")];

    // Assert
    expect(libelles).toEqual(["kg (en)", "livre", "inconnue"]);
  });

  it("ne propose que les valeurs en vigueur, plus celles déjà choisies", () => {
    // Act
    const proposees = [choixPossibles([KG, LIVRE], ["u-lb"]), choixPossibles([KG, LIVRE], [])];

    // Assert
    expect(proposees).toEqual([[KG, LIVRE], [KG]]);
  });

  it("offre les valeurs proposées comme options libellées", () => {
    // Act
    const options = [optionsReferences([KG, LIVRE], "fr-CA"), optionsReferences([KG, LIVRE], "fr-CA", ["u-lb"])];

    // Assert
    expect(options).toEqual([[{ valeur: "u-kg", libelle: "kg" }], [{ valeur: "u-kg", libelle: "kg" }, { valeur: "u-lb", libelle: "livre" }]]);
  });

  it("nomme un fournisseur par son code et son nom, sinon par son identifiant", () => {
    // Act
    const noms = [nomFournisseur([{ id: "f", code: "DN", nom: "Distribution Nord" }], "f"), nomFournisseur([], "f")];

    // Assert
    expect(noms).toEqual(["DN — Distribution Nord", "f"]);
  });

  it("sépare les allergènes contenus des traces possibles", () => {
    // Arrange
    const allergenes = [{ allergeneId: "u-kg", presence: "CONTIENT" as const }, { allergeneId: "x", presence: "TRACES" as const }];

    // Act
    const parPresence = [allergenesDe(allergenes, "CONTIENT", [KG], "fr-CA"), allergenesDe(allergenes, "TRACES", [KG], "fr-CA")];

    // Assert
    expect(parPresence).toEqual([["kg"], ["x"]]);
  });
});
