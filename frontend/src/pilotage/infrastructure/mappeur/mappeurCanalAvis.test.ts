import { describe, expect, it } from "vitest";
import { versCanalAvis } from "./mappeurCanalAvis";

describe("mappeur du canal des avis d'alertes", () => {
  it("tient une réponse sans champ pour « aucune adresse, pas de courriel », au plafond par défaut", () => {
    // Act
    const canal = versCanalAvis({});

    // Assert
    expect(canal).toEqual({ adresse: null, courriel: false, consentiLe: null, retireLe: null, langue: "fr-CA", plafondQuotidien: 4 });
  });

  it("garde le consentement, la langue et le plafond reçus", () => {
    // Act
    const canal = versCanalAvis({ adresse: "chef@exemple.test", courriel: true, consentiLe: "2026-12-20T15:00:00Z", langue: "en-CA",
      plafondQuotidien: 2 });

    // Assert
    expect(canal).toEqual({ adresse: "chef@exemple.test", courriel: true, consentiLe: "2026-12-20T15:00:00Z", retireLe: null, langue: "en-CA",
      plafondQuotidien: 2 });
  });
});
