import { describe, expect, it } from "vitest";
import { libelleSaisi } from "./libelleSaisi";

describe("libelleSaisi", () => {
  it.each([
    ["fr-CA", "Allergènes"],
    ["en-CA", ""],
  ])("préremplit la langue %s par « %s »", (langue, attendu) => {
    // Act
    const libelle = libelleSaisi({ "fr-CA": "Allergènes" }, langue);

    // Assert
    expect(libelle).toBe(attendu);
  });
});
