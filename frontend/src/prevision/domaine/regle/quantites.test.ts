import { describe, expect, it } from "vitest";
import type { FacteurQuantite } from "../modele/Quantites";
import { sommeEffets, STRATEGIES_QUANTITES, valeurFacteurQuantite } from "./quantites";

function facteur(source: FacteurQuantite["source"], valeur: number, effet = 0): FacteurQuantite {
  return { source, retenu: true, valeur, effet, observations: 0 };
}

describe("quantités recommandées", () => {
  it("écrit la popularité en pourcentage", () => {
    // Act
    const texte = valeurFacteurQuantite(facteur("POPULARITE", 37.5), "fr-CA");

    // Assert
    expect(texte).toBe("37,5 %");
  });

  it("écrit la consommation en portions par convive à deux décimales", () => {
    // Act
    const texte = valeurFacteurQuantite(facteur("CONSOMMATION", 1.1), "en-CA");

    // Assert
    expect(texte).toBe("1.10");
  });

  it("écrit les présences et les surplus en nombre", () => {
    // Act
    const texte = valeurFacteurQuantite(facteur("SURPLUS", 1200), "en-CA");

    // Assert
    expect(texte).toBe("1,200");
  });

  it("additionne les effets en la quantité", () => {
    // Act
    const somme = sommeEffets([facteur("FREQUENTATION", 148, 148), facteur("POPULARITE", 30, -104), facteur("SURPLUS", 6, -6)]);

    // Assert
    expect(somme).toBe(38);
  });

  it("offre les deux stratégies du logiciel", () => {
    // Act
    const strategies = STRATEGIES_QUANTITES;

    // Assert
    expect(strategies).toEqual(["consommation-observee", "parts-prevues"]);
  });
});
