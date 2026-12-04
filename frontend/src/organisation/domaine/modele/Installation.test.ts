import { describe, expect, it } from "vitest";
import { peutEtreFermee, type Installation } from "./Installation";

const OUVERT: Installation = { id: "i", code: "CAMP-NORD", nom: "Camp Nord", activeDu: "2020-01-01", activeAu: null, estActive: true,
  typeId: null, regionId: null, fuseau: "America/Toronto", capacite: null };

describe("Installation", () => {
  it("peut être fermée tant qu'aucune fermeture n'est enregistrée", () => {
    // Act
    const resultat = peutEtreFermee(OUVERT);

    // Assert
    expect(resultat).toBe(true);
  });

  it("ne se ferme qu'une fois", () => {
    // Act
    const resultat = peutEtreFermee({ ...OUVERT, activeAu: "2027-03-31" });

    // Assert
    expect(resultat).toBe(false);
  });
});
