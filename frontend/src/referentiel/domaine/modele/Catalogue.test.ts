import { describe, expect, it } from "vitest";
import { changementPossible, etatValeur, peutEtreRetiree, type ValeurCatalogue } from "./Catalogue";

const EN_VIGUEUR: ValeurCatalogue = {
  id: "v", catalogueId: "c", code: "SESAME", libelles: { "fr-CA": "SESAME" }, ordre: 0, effetDu: "2020-01-01", effetAu: null,
  estEnVigueur: true, estSuspendue: false,
};
const SUSPENDUE: ValeurCatalogue = { ...EN_VIGUEUR, estEnVigueur: false, estSuspendue: true };
const RETIREE: ValeurCatalogue = { ...EN_VIGUEUR, effetAu: "2026-01-01", estEnVigueur: false };

describe("Catalogue", () => {
  it("permet de retirer une valeur jamais retirée", () => {
    // Act
    const resultat = peutEtreRetiree(EN_VIGUEUR);

    // Assert
    expect(resultat).toBe(true);
  });

  it("ne retire pas deux fois une valeur", () => {
    // Act
    const resultat = peutEtreRetiree({ ...EN_VIGUEUR, effetAu: "2026-01-01" });

    // Assert
    expect(resultat).toBe(false);
  });

  it("propose de suspendre une valeur proposée", () => {
    // Act
    const resultat = changementPossible(EN_VIGUEUR);

    // Assert
    expect(resultat).toBe("suspension");
  });

  it("propose de réactiver une valeur suspendue", () => {
    // Act
    const resultat = changementPossible(SUSPENDUE);

    // Assert
    expect(resultat).toBe("reactivation");
  });

  it("ne suspend ni ne réactive une valeur retirée", () => {
    // Act
    const resultat = changementPossible({ ...RETIREE, estSuspendue: true });

    // Assert
    expect(resultat).toBeNull();
  });

  it.each([
    ["en vigueur", EN_VIGUEUR, "enVigueur"],
    ["suspendue", SUSPENDUE, "suspendue"],
    ["retirée", RETIREE, "horsVigueur"],
    ["suspendue puis retirée", { ...RETIREE, estSuspendue: true }, "horsVigueur"],
  ] as const)("affiche l'état d'une valeur %s", (_cas, valeur, attendu) => {
    // Act
    const resultat = etatValeur(valeur);

    // Assert
    expect(resultat).toBe(attendu);
  });
});
