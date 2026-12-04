import { describe, expect, it } from "vitest";
import { AUCUN_FILTRE } from "../modele/Recette";
import { filtresDeParametres, nombreDeFiltres, parametresDeFiltres } from "./filtres";

describe("filtres du bottin", () => {
  it("lit les filtres de l'adresse", () => {
    // Arrange
    const parametres = new URLSearchParams({ recherche: "poulet", typePlatId: "t", allergeneExcluId: "a", etat: "PROPOSEE" });

    // Act
    const filtres = filtresDeParametres((cle) => parametres.get(cle));

    // Assert
    expect(filtres).toEqual({ recherche: "poulet", typePlatId: "t", allergeneExcluId: "a", etat: "PROPOSEE" });
  });

  it("ignore un état inconnu et un filtre absent", () => {
    // Arrange
    const parametres = new URLSearchParams({ etat: "ARCHIVEE" });

    // Act
    const filtres = filtresDeParametres((cle) => parametres.get(cle));

    // Assert
    expect(filtres).toEqual(AUCUN_FILTRE);
  });

  it("n'écrit dans l'adresse que les filtres appliqués", () => {
    // Act
    const parametres = parametresDeFiltres({ ...AUCUN_FILTRE, recherche: "crêpes", etat: "BROUILLON", typePlatId: "  " });

    // Assert
    expect(parametres).toEqual({ recherche: "crêpes", etat: "BROUILLON" });
  });

  it("compte les filtres appliqués", () => {
    // Act
    const nombre = nombreDeFiltres({ ...AUCUN_FILTRE, allergeneExcluId: "a", etat: "ACTIVE" });

    // Assert
    expect(nombre).toBe(2);
  });
});
