import { describe, expect, it } from "vitest";
import type { Photo } from "../modele/Photo";
import { estTropLourde, MAXIMUM_PHOTOS, peutAjouterPhoto, positionBornee, TAILLE_MAXIMALE_PHOTO, typeDEnvoi } from "./photos";

function photos(nombre: number): Photo[] {
  return Array.from({ length: nombre }, (_, rang) => ({ id: `p${String(rang)}`, rang: rang + 1, texteRemplacement: "Assiette",
    typeMedia: "image/jpeg", largeur: 800, hauteur: 600, octets: 1000, version: 0 }));
}

describe("photos", () => {
  it.each([[0, true], [MAXIMUM_PHOTOS - 1, true], [MAXIMUM_PHOTOS, false]])("admet un ajout à %i photographies : %s",
    (nombre, attendu) => {
      // Act
      const admis = peutAjouterPhoto(photos(nombre));

      // Assert
      expect(admis).toBe(attendu);
    });

  it.each([[TAILLE_MAXIMALE_PHOTO, false], [TAILLE_MAXIMALE_PHOTO + 1, true]])("juge trop lourd un fichier de %i octets : %s",
    (taille, attendu) => {
      // Arrange
      const fichier = { size: taille } as Blob;

      // Act
      const lourd = estTropLourde(fichier);

      // Assert
      expect(lourd).toBe(attendu);
    });

  it.each([["image/png", "image/png"], ["image/jpeg", "image/jpeg"], ["image/gif", "image/jpeg"], ["", "image/jpeg"]])(
    "envoie un fichier de type « %s » comme %s", (type, attendu) => {
      // Arrange
      const fichier = new Blob(["x"], { type });

      // Act
      const envoi = typeDEnvoi(fichier);

      // Assert
      expect(envoi).toBe(attendu);
    });

  it.each([[0, 3, 0], [2, 3, 2], [3, 3, 2], [5, 0, 0], [-1, 2, 0]])("borne la position %i dans un album de %i : %i",
    (position, nombre, attendue) => {
      // Act
      const bornee = positionBornee(position, nombre);

      // Assert
      expect(bornee).toBe(attendue);
    });
});
