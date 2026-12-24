import { describe, expect, it } from "vitest";
import { correspondALaRecherche } from "./rechercheOptions";

describe("recherche dans une liste de cases (VM-14b)", () => {
  it.each([
    ["Cafétéria de Hull — Réfectoire 4e", "cafeteria refectoire", true],
    ["Cafétéria de Hull — Réfectoire 4e", "RÉFECTOIRE hull", true],
    ["Cafétéria de Hull — Réfectoire 4e", "", true],
    ["Cafétéria de Hull — Réfectoire 4e", "   ", true],
    ["Cafétéria de Hull — Réfectoire 4e", "gatineau", false],
    ["Cafétéria de Hull — Réfectoire 4e", "hull cuisine", false],
  ])("« %s » et la saisie « %s » : %s", (libelle, saisie, attendu) => {
    // Act
    const correspond = correspondALaRecherche(libelle, saisie);

    // Assert
    expect(correspond).toBe(attendu);
  });
});
