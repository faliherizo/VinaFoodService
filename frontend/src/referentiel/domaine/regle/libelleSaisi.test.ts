import { describe, expect, it } from "vitest";
import { libelleSaisi } from "./libelleSaisi";

describe("libelleSaisi", () => {
  it.each([
    ["fr-CA", "Pathogènes"],
    ["en-CA", ""],
  ])("préremplit la langue %s par « %s »", (langue, attendu) => {
    // Act
    const libelle = libelleSaisi({ "fr-CA": "Pathogènes" }, langue);

    // Assert
    expect(libelle).toBe(attendu);
  });
});
