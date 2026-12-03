import { describe, expect, it } from "vitest";
import { creerI18n } from "./creerI18n";

describe("creerI18n", () => {
  it.each([["fr-CA", "Recherche de patients"], ["en-CA", "Patient search"], ["es-MX", "Recherche de patients"]])(
    "en %s traduit le titre de la recherche par « %s »", (langue, attendu) => {
      // Act
      const i18n = creerI18n(langue);

      // Assert
      expect(i18n.t("patient.recherche.titre")).toBe(attendu);
    });

  it("utilise le français canadien par défaut", () => {
    // Act
    const i18n = creerI18n();

    // Assert
    expect(i18n.language).toBe("fr-CA");
  });
});
