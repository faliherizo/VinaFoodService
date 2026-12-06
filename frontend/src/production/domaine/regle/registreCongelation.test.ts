import { describe, expect, it } from "vitest";
import { registreDemande } from "./production";

describe("registreDemande — registre de congélation offert (VF-12, EF-44)", () => {
  it.each([
    ["congelation", "congelation"],
    ["pertes", "pertes"],
    ["surplus", "surplus"],
    [null, "surplus"],
  ] as const)("rend le registre demandé « %s » quand l'écran offre la congélation", (valeur, attendu) => {
    // Act
    const registre = registreDemande(valeur, true);

    // Assert
    expect(registre).toBe(attendu);
  });
});
