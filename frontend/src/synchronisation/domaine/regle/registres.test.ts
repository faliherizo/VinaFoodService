import { describe, expect, it } from "vitest";
import { JOURNEE_REGISTRES } from "../../../test/donneesSynchronisation";
import { lireQuantite, metsDuRepas, premierRepasPlanifie, texteFacultatif } from "./registres";

const JOURNEE = JOURNEE_REGISTRES;

describe("registres hors ligne — lecture des saisies", () => {
  it.each([["12", 12], ["2,5", 2.5], [" 0 ", 0]])("lit la quantité « %s »", (saisie, attendue) => {
    // Act
    const lue = lireQuantite(saisie, true);

    // Assert
    expect(lue).toEqual({ estValide: true, valeur: attendue });
  });

  it.each([["", true], ["-1", false], ["abc", false], ["-0,5", true]])("refuse « %s » (requise : %s)", (saisie, estRequise) => {
    // Act
    const lue = lireQuantite(saisie, estRequise);

    // Assert
    expect(lue).toEqual({ estValide: false });
  });

  it("rend absente une quantité facultative laissée vide", () => {
    // Act
    const lue = lireQuantite("  ", false);

    // Assert
    expect(lue).toEqual({ estValide: true, valeur: null });
  });

  it("rend absent un texte vide et rogne un texte saisi", () => {
    // Act
    const resultats = [texteFacultatif("  "), texteFacultatif(" L-77 ")];

    // Assert
    expect(resultats).toEqual([null, "L-77"]);
  });
});

describe("registres hors ligne — repas du jour", () => {
  it("rend les mets planifiés d'un repas dans l'ordre du registre", () => {
    // Act
    const mets = metsDuRepas(JOURNEE, "diner").map((production) => production.recetteId);

    // Assert
    expect(mets).toEqual(["pate", "soupe"]);
  });

  it("choisit par défaut le premier repas qui compte un mets planifié", () => {
    // Arrange
    const journee = { ...JOURNEE, typesRepas: [...JOURNEE.typesRepas].reverse() };

    // Act
    const repas = premierRepasPlanifie(journee);

    // Assert
    expect(repas).toBe("diner");
  });

  it("ne choisit aucun repas quand aucun mets n'est planifié", () => {
    // Act
    const repas = premierRepasPlanifie({ ...JOURNEE, productions: [] });

    // Assert
    expect(repas).toBe("");
  });
});
