import { describe, expect, it } from "vitest";
import type { FacteurRecommandation } from "../modele/Recommandation";
import { effetSigne, METS_MAX_RECOMMANDATION, recettesDemandees, recommandationDe, valeurFacteur } from "./recommandation";

function facteur(source: FacteurRecommandation["source"], valeur: number, effet = 0): FacteurRecommandation {
  return { source, retenu: true, valeur, effet, observations: 0 };
}

describe("recommandation", () => {
  it("demande chaque mets planifié une fois, triés, au plus trente", () => {
    // Arrange
    const lignes = [{ recetteId: "b" }, { recetteId: "a" }, { recetteId: "b" },
      ...Array.from({ length: 40 }, (_valeur, rang) => ({ recetteId: `z${String(rang).padStart(2, "0")}` }))];

    // Act
    const recettes = recettesDemandees(lignes);

    // Assert
    expect(recettes).toHaveLength(METS_MAX_RECOMMANDATION);
    expect(recettes.slice(0, 3)).toEqual(["a", "b", "z00"]);
  });

  it("ne trouve aucune recommandation sans réponse", () => {
    // Act
    const mets = recommandationDe(null, "a");

    // Assert
    expect(mets).toBeNull();
  });

  it("signe les effets positifs, négatifs et nuls", () => {
    // Act
    const effets = [5, -6, 0].map((effet) => effetSigne(facteur("SURPLUS", 0, effet), String));

    // Assert
    expect(effets).toEqual(["+5", "−6", "0"]);
  });

  it("écrit la popularité en pourcentage, la consommation à deux décimales et les présences en entier", () => {
    // Act
    const valeurs = [valeurFacteur(facteur("POPULARITE", 37.5), "en-CA"), valeurFacteur(facteur("CONSOMMATION", 1.1), "en-CA"),
      valeurFacteur(facteur("FREQUENTATION", 1480), "en-CA")];

    // Assert
    expect(valeurs).toEqual(["37.5%", "1.10", "1,480"]);
  });
});
