import { describe, expect, it } from "vitest";
import { peutEtreFermee, type Installation } from "./Installation";

const OUVERTE: Installation = { id: "i", code: "HGAT", nom: "Hôpital", activeDu: "2020-01-01", activeAu: null, estActive: true, typeId: null };

describe("Installation", () => {
  it("peut être fermée tant qu'aucune fermeture n'est enregistrée", () => {
    // Act
    const resultat = peutEtreFermee(OUVERTE);

    // Assert
    expect(resultat).toBe(true);
  });

  it("ne se ferme qu'une fois", () => {
    // Act
    const resultat = peutEtreFermee({ ...OUVERTE, activeAu: "2027-03-31" });

    // Assert
    expect(resultat).toBe(false);
  });
});
