import { describe, expect, it } from "vitest";
import { formaterInstant, formaterJour, formaterPourcentage, formaterQuantite, nombreSaisi, quantiteApresPas } from "./quantites";

describe("nombreSaisi", () => {
  it.each([["12,5", 12.5], [" 1 000,25 ", 1000.25], ["−3", -3], ["-0.5", -0.5], ["", null], ["abc", null]])(
    "lit « %s »", (saisie, attendu) => {
      // Act
      const valeur = nombreSaisi(saisie);

      // Assert
      expect(valeur).toBe(attendu);
    });
});

describe("quantiteApresPas", () => {
  it.each([["2,5", 1, "3,5"], ["0", -1, "0"], ["", 1, "1"], ["x", -1, "0"], ["0,1", 0.2, "0,3"]])(
    "« %s » avec un pas de %d donne « %s »", (saisie, pas, attendu) => {
      // Act
      const suivante = quantiteApresPas(saisie, pas, "fr-CA");

      // Assert
      expect(suivante).toBe(attendu);
    });
});

describe("formats", () => {
  it("écrit une quantité, signée ou non", () => {
    // Act
    const textes = [formaterQuantite(-1.5, "fr-CA", true), formaterQuantite(2, "fr-CA", true), formaterQuantite(0, "fr-CA", true),
      formaterQuantite(12.5, "en-CA")];

    // Assert
    expect(textes).toEqual(["-1,5", "+2", "0", "12.5"]);
  });

  it("écrit un pourcentage signé, ou rien sans pourcentage", () => {
    // Act
    const textes = [formaterPourcentage(-85, "en-CA"), formaterPourcentage(null, "fr-CA")];

    // Assert
    expect(textes).toEqual(["-85.0%", null]);
  });

  it("écrit un instant dans la langue", () => {
    // Act
    const texte = formaterInstant("2026-12-04T13:40:00Z", "en-CA");

    // Assert
    expect(texte).toMatch(/2026/);
  });
});

describe("formaterJour", () => {
  it("écrit le jour d'un instant", () => {
    // Act
    const texte = formaterJour("2026-11-30T15:00:00Z", "fr-CA");

    // Assert
    expect(texte).toBe("30 novembre 2026");
  });
});
