import { describe, expect, it } from "vitest";
import { decisionRenouvellement, delaiApplicable, expirationJeton } from "./renouvellement";

const INACTIVITE = 30 * 60_000;

describe("decisionRenouvellement", () => {
  it.each([
    ["inactive depuis le délai", { maintenant: INACTIVITE, derniereActivite: 0, inactivite: INACTIVITE, expirationJeton: INACTIVITE + 1 }, "fermer"],
    ["active, jeton près de l'échéance", { maintenant: 1000, derniereActivite: 900, inactivite: INACTIVITE, expirationJeton: 61_000 }, "renouveler"],
    ["active, jeton encore valide", { maintenant: 1000, derniereActivite: 900, inactivite: INACTIVITE, expirationJeton: 62_000 }, "attendre"],
  ] as const)("%s → %s", (_cas, etat, attendue) => {
    // Act
    const decision = decisionRenouvellement(etat);

    // Assert
    expect(decision).toBe(attendue);
  });
});

describe("expirationJeton", () => {
  const charge = (contenu: object) => `e.${btoa(JSON.stringify(contenu)).replace(/=+$/, "")}.s`;

  it.each([
    ["exp lisible", charge({ exp: 1000 }), 1_000_000],
    ["exp absente", charge({ sub: "x" }), 0],
    ["charge illisible", "e.%%%.s", 0],
    ["charge qui n'est pas un objet", `e.${btoa("42")}.s`, 0],
    ["charge nulle", `e.${btoa("null")}.s`, 0],
    ["jeton sans charge", "jeton", 0],
  ] as const)("%s → %d", (_cas, jeton, attendue) => {
    // Act
    const expiration = expirationJeton(jeton);

    // Assert
    expect(expiration).toBe(attendue);
  });
});

describe("delaiApplicable", () => {
  it.each([
    [1000, 2000, 1000],
    [3000, 2000, 2000],
    [null, 2000, 2000],
    [1000, null, 1000],
    [null, null, null],
  ])("retient le plus court de %s et %s : %s", (fournisseur, tenant, attendu) => {
    // Act
    const delai = delaiApplicable(fournisseur, tenant);

    // Assert
    expect(delai).toBe(attendu);
  });
});
