import { describe, expect, it } from "vitest";
import { versTypeIdentifiant } from "./mappeurTypeIdentifiant";

describe("mappeurTypeIdentifiant", () => {
  it.each([["MODEREE", "MODEREE"], ["NOUVELLE", "ELEVEE"]])("sensibilité %s → %s (le doute protège)", (recue, attendue) => {
    // Act
    const type = versTypeIdentifiant({ id: "t", code: "X", libelles: { "fr-CA": "X" }, sensibilite: recue, estActif: true });

    // Assert
    expect(type.sensibilite).toBe(attendue);
  });
});
