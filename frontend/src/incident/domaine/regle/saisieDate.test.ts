import { describe, expect, it } from "vitest";
import { depuisSaisieLocale, versSaisieLocale } from "./saisieDate";

describe("saisieDate", () => {
  it("fait l'aller-retour entre un instant et un champ datetime-local à la minute près", () => {
    // Act
    const saisie = versSaisieLocale("2026-11-12T21:05:00.000Z");

    // Assert
    expect(saisie).toMatch(/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/);
    expect(depuisSaisieLocale(saisie)).toBe("2026-11-12T21:05:00.000Z");
  });

  it("rend null pour une saisie vide ou illisible", () => {
    // Act
    const vide = depuisSaisieLocale("");

    // Assert
    expect(vide).toBeNull();
    expect(depuisSaisieLocale("pas une date")).toBeNull();
  });
});
