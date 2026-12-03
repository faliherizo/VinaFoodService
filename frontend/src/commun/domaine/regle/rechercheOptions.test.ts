import { describe, expect, it } from "vitest";
import { correspondALaRecherche } from "./rechercheOptions";

describe("recherche dans une liste de cases (VM-14b)", () => {
  it.each([
    ["Hôpital de Hull — Médecine 4e", "hopital medecine", true],
    ["Hôpital de Hull — Médecine 4e", "MÉDECINE hull", true],
    ["Hôpital de Hull — Médecine 4e", "", true],
    ["Hôpital de Hull — Médecine 4e", "   ", true],
    ["Hôpital de Hull — Médecine 4e", "gatineau", false],
    ["Hôpital de Hull — Médecine 4e", "hull chirurgie", false],
  ])("« %s » et la saisie « %s » : %s", (libelle, saisie, attendu) => {
    // Act
    const correspond = correspondALaRecherche(libelle, saisie);

    // Assert
    expect(correspond).toBe(attendu);
  });
});
