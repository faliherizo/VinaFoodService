import { describe, expect, it } from "vitest";
import type { Reference } from "../modele/Inventaire";
import { enVigueur, libelleReference } from "./references";

const BRIS: Reference = { id: "m-bris", code: "BRIS", libelles: { "fr-CA": "Bris", "en-CA": "Breakage" }, estEnVigueur: true };
const DON: Reference = { id: "m-don", code: "DON", libelles: {}, estEnVigueur: false };

describe("références de l'inventaire", () => {
  it("nomme une valeur dans la langue, par son code sans libellé, par son identifiant si elle est inconnue", () => {
    // Act
    const libelles = [libelleReference([BRIS, DON], "m-bris", "en-CA"), libelleReference([BRIS, DON], "m-don", "fr-CA"),
      libelleReference([BRIS], "inconnue", "fr-CA")];

    // Assert
    expect(libelles).toEqual(["Breakage", "DON", "inconnue"]);
  });

  it("ne propose que les valeurs en vigueur", () => {
    // Act
    const proposees = enVigueur([BRIS, DON]);

    // Assert
    expect(proposees).toEqual([BRIS]);
  });
});
