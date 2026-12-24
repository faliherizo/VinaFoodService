import { describe, expect, it } from "vitest";
import type { CoutRecette, LigneCout } from "../modele/Cout";
import { lignesSansCout, montantSaisi, nombrePartiels } from "./montants";
import { libelleReference } from "./references";

const CHIFFREE: LigneCout = { rang: 1, denreeId: "d1", denree: "Poulet", quantite: 1.2, uniteId: "kg", cout: 7.87, cause: null, offre: null };
const SANS_PRIX: LigneCout = { ...CHIFFREE, rang: 2, cout: null, cause: "SANS_PRIX" };

function recette(estPartiel: boolean, lignes: readonly LigneCout[]): CoutRecette {
  return { recetteId: "r", nom: "Sauté", typePlatId: "t", version: 1, portions: 10, cout: 7.87, coutParPortion: 0.79, estPartiel,
    devise: "CAD", intervalle: null, lignes };
}

describe("montants", () => {
  it.each([["0,70", 0.7], [" 1 200,50 ", 1200.5], ["12", 12], ["", null], ["   ", null], ["abc", null], ["1,2,3", null]])(
    "lit la saisie « %s »", (saisie, attendu) => {
      // Act
      const valeur = montantSaisi(saisie);

      // Assert
      expect(valeur).toBe(attendu);
    });

  it("ne garde que les lignes sans coût", () => {
    // Act
    const lignes = lignesSansCout(recette(true, [CHIFFREE, SANS_PRIX]));

    // Assert
    expect(lignes).toEqual([SANS_PRIX]);
  });

  it("compte les recettes au coût partiel", () => {
    // Act
    const nombre = nombrePartiels([recette(true, [SANS_PRIX]), recette(false, [CHIFFREE]), recette(true, [SANS_PRIX])]);

    // Assert
    expect(nombre).toBe(2);
  });
});

describe("libelleReference", () => {
  const TYPES = [{ id: "t", code: "CASSEROLE", libelles: { "fr-CA": "Casserole", "en-CA": "Casserole dish" } },
    { id: "u", code: "SOUPE", libelles: {} }];

  it.each([["t", "en-CA", "Casserole dish"], ["t", "es", "Casserole"], ["u", "fr-CA", "SOUPE"], ["inconnu", "fr-CA", "inconnu"]])(
    "nomme %s en %s", (id, langue, attendu) => {
      // Act
      const libelle = libelleReference(TYPES, id, langue);

      // Assert
      expect(libelle).toBe(attendu);
    });
});
