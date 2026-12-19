import { describe, expect, it } from "vitest";
import { peutJoindre, PIECES_MAX, pieceTropLourde, TAILLE_MAXIMALE_PIECE } from "./piecesJointes";

describe("piecesJointes — règles d'ajout (VF-41)", () => {
  it.each([["BROUILLON", 0, true], ["EMISE", PIECES_MAX - 1, true], ["ACCEPTEE", PIECES_MAX, false], ["REFUSEE", 0, false],
    ["REGLEE", 0, false]] as const)("joindre à une demande %s qui porte %i pièce(s) : %s", (etat, jointes, attendu) => {
    // Act
    const permis = peutJoindre(etat, jointes);

    // Assert
    expect(permis).toBe(attendu);
  });

  it("refuse un fichier vide ou au-delà de 5 Mio, accepte la borne", () => {
    // Arrange
    const taille = (octets: number) => ({ size: octets }) as Blob;

    // Act
    const jugements = [0, 1, TAILLE_MAXIMALE_PIECE, TAILLE_MAXIMALE_PIECE + 1].map((octets) => pieceTropLourde(taille(octets)));

    // Assert
    expect(jugements).toEqual([true, false, false, true]);
  });
});
