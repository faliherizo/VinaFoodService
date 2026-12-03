import { describe, expect, it } from "vitest";
import { estSessionLocale } from "./sessionLocale";

const jeton = (contenu: object) => `e.${btoa(JSON.stringify(contenu)).replace(/=+$/, "")}.s`;

describe("estSessionLocale", () => {
  it.each([
    ["session locale (génération du compte)", jeton({ iss: "urn:exploitation:quelconque", sub: "x", generation: 2 }), true],
    ["émise par un fournisseur d'identité", jeton({ iss: "https://login.exemple.test/a/v2.0" }), false],
    ["sans revendication (démonstration)", jeton({ sub: "x" }), false],
    ["génération non numérique", jeton({ generation: "2" }), false],
    ["charge illisible", "e.%%%.s", false],
    ["session fermée (jeton vide)", "", false],
  ] as const)("%s → %s", (_cas, valeur, attendue) => {
    // Act
    const estLocale = estSessionLocale(valeur);

    // Assert
    expect(estLocale).toBe(attendue);
  });
});
