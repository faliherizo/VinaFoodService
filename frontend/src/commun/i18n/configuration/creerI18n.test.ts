import { describe, expect, it } from "vitest";
import { creerI18n } from "./creerI18n";

describe("creerI18n", () => {
  it.each([["fr-CA", "Bottin de recettes"], ["en-CA", "Recipe book"], ["es-MX", "Bottin de recettes"]])(
    "en %s traduit le titre du bottin par « %s »", (langue, attendu) => {
      // Act
      const i18n = creerI18n(langue);

      // Assert
      expect(i18n.t("recette.titre")).toBe(attendu);
    });

  it("utilise le français canadien par défaut", () => {
    // Act
    const i18n = creerI18n();

    // Assert
    expect(i18n.language).toBe("fr-CA");
  });
});
