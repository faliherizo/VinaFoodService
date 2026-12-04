import { describe, expect, it } from "vitest";
import { formaterDateCivile, formaterListe, formaterNombre } from "./formatsLocaux";

describe("formats selon la langue", () => {
  it.each([
    ["fr-CA", "4 janvier 2027"],
    ["en-CA", "January 4, 2027"],
  ])("formate une date civile en %s sans décalage de fuseau", (langue, attendu) => {
    // Act
    const texte = formaterDateCivile("2027-01-04", langue);

    // Assert
    expect(texte).toBe(attendu);
  });

  it.each([
    ["fr-CA", "1 200"],
    ["en-CA", "1,200"],
  ])("formate un nombre en %s", (langue, attendu) => {
    // Act
    const texte = formaterNombre(1200, langue);

    // Assert
    expect(texte).toBe(attendu);
  });

  it.each([
    ["fr-CA", "A, B et C"],
    ["en-CA", "A, B and C"],
  ])("énumère une liste en %s", (langue, attendu) => {
    // Act
    const texte = formaterListe(["A", "B", "C"], langue);

    // Assert
    expect(texte).toBe(attendu);
  });
});
