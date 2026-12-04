import { describe, expect, it } from "vitest";
import type { Recette } from "../modele/Recette";
import { commandesPermises, dateDeLInstant, lirePortions, numeroAffiche, peutOuvrirVersion } from "./versions";

const JALON = { creeeLe: "2026-11-01T15:00:00Z", activeeLe: null, remplaceeLe: null };
const RECETTE: Recette = { id: "r", nom: "Poulet", typePlatId: "t", etat: "PROPOSEE", versionActive: 2, versionBrouillon: 3, version: 4,
  versions: [{ ...JALON, numero: 1, etat: "REMPLACEE" }, { ...JALON, numero: 2, etat: "ACTIVE" }, { ...JALON, numero: 3, etat: "BROUILLON" }] };
const TOUS = { peutEcrire: true, peutProposer: true, peutApprouver: true };

describe("numeroAffiche", () => {
  it("rend la version demandée si la recette la compte", () => {
    // Act
    const numero = numeroAffiche(RECETTE, "1");

    // Assert
    expect(numero).toBe(1);
  });

  it.each([[null], ["9"], ["abc"]])("rend la version active pour la demande %s", (demande) => {
    // Act
    const numero = numeroAffiche(RECETTE, demande);

    // Assert
    expect(numero).toBe(2);
  });

  it("rend le brouillon d'une recette sans version active", () => {
    // Act
    const numero = numeroAffiche({ ...RECETTE, versionActive: null }, null);

    // Assert
    expect(numero).toBe(3);
  });

  it("rend la version la plus récente, sinon aucune", () => {
    // Arrange
    const sansEtat = { ...RECETTE, versionActive: null, versionBrouillon: null };

    // Act
    const numeros = [numeroAffiche(sansEtat, null), numeroAffiche({ ...sansEtat, versions: [] }, null)];

    // Assert
    expect(numeros).toEqual([3, null]);
  });
});

describe("peutOuvrirVersion", () => {
  it.each([[2, null, true], [2, 3, false], [null, 1, false]])("active %s, brouillon %s : %s", (active, brouillon, attendu) => {
    // Act
    const permis = peutOuvrirVersion({ ...RECETTE, versionActive: active, versionBrouillon: brouillon });

    // Assert
    expect(permis).toBe(attendu);
  });
});

describe("commandesPermises", () => {
  it("avec un brouillon ouvert, propose de le modifier et de l'activer, pas d'en ouvrir un autre", () => {
    // Act
    const commandes = commandesPermises(RECETTE, TOUS);

    // Assert
    expect(commandes).toEqual({ nouvelleVersion: false, modifierBrouillon: true, activerBrouillon: true, modifierFiche: true });
  });

  it("sans brouillon, propose une nouvelle version à qui peut proposer", () => {
    // Act
    const commandes = commandesPermises({ ...RECETTE, versionBrouillon: null }, TOUS);

    // Assert
    expect(commandes).toEqual({ nouvelleVersion: true, modifierBrouillon: false, activerBrouillon: false, modifierFiche: true });
  });

  it("sans permission, ne propose rien", () => {
    // Act
    const commandes = commandesPermises(RECETTE, { peutEcrire: false, peutProposer: false, peutApprouver: false });

    // Assert
    expect(commandes).toEqual({ nouvelleVersion: false, modifierBrouillon: false, activerBrouillon: false, modifierFiche: false });
  });
});

describe("lirePortions", () => {
  it.each([["148", 148], [" 1 ", 1], ["100000", 100_000]])("lit « %s »", (saisie, attendu) => {
    // Act
    const portions = lirePortions(saisie);

    // Assert
    expect(portions).toBe(attendu);
  });

  it.each([[""], ["0"], ["100001"], ["1,5"], ["-3"], ["abc"], ["1000000"]])("refuse « %s »", (saisie) => {
    // Act
    const portions = lirePortions(saisie);

    // Assert
    expect(portions).toBeNull();
  });
});

describe("dateDeLInstant", () => {
  it("rend la date locale au format AAAA-MM-JJ", () => {
    // Arrange
    const instant = new Date(2026, 10, 2, 12, 0).toISOString();

    // Act
    const date = dateDeLInstant(instant);

    // Assert
    expect(date).toBe("2026-11-02");
  });

  it("rend un instant illisible tel quel", () => {
    // Act
    const date = dateDeLInstant("hier");

    // Assert
    expect(date).toBe("hier");
  });
});
