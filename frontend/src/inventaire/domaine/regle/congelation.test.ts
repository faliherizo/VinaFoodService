import { describe, expect, it } from "vitest";
import { dateLimite, estDureeLisible, jourLocal } from "./congelation";

describe("date limite d'utilisation calculée", () => {
  it("ajoute des mois, des semaines et des jours au jour de congélation", () => {
    // Act
    const troisMois = dateLimite("2026-12-03", "P3M");

    // Assert
    expect(troisMois).toBe("2027-03-03");
    expect(dateLimite("2026-12-03", "P14D")).toBe("2026-12-17");
    expect(dateLimite("2026-12-03", "P2W")).toBe("2026-12-17");
    expect(dateLimite("2026-12-03", "P1Y6M")).toBe("2028-06-03");
  });

  it("ramène au dernier jour du mois comme le serveur", () => {
    // Act
    const fevrier = dateLimite("2027-01-31", "P1M");

    // Assert
    expect(fevrier).toBe("2027-02-28");
    expect(dateLimite("2027-01-31", "P1M1D")).toBe("2027-03-01");
  });

  it("ne calcule rien pour une saisie ou une durée illisible, nulle ou trop longue", () => {
    // Act
    const sansJour = dateLimite("", "P3M");

    // Assert
    expect(sansJour).toBeNull();
    expect(dateLimite("2026-12-03", "TROIS_MOIS")).toBeNull();
    expect(dateLimite("2026-12-03", "P")).toBeNull();
    expect(dateLimite("2026-12-03", "P0D")).toBeNull();
    expect(dateLimite("2026-12-03", "P25M")).toBeNull();
    expect(dateLimite("2026-12-03", "P2Y")).toBe("2028-12-03");
    expect(dateLimite("2026-12-03", "P2Y1D")).toBeNull();
  });

  it("reconnaît les codes de durée acceptés", () => {
    // Act
    const lisible = estDureeLisible("P3M");

    // Assert
    expect(lisible).toBe(true);
    expect(estDureeLisible("LONGUE")).toBe(false);
  });

  it("propose le jour civil local", () => {
    // Act
    const jour = jourLocal(new Date(2026, 0, 5, 23, 30));

    // Assert
    expect(jour).toBe("2026-01-05");
  });
});
