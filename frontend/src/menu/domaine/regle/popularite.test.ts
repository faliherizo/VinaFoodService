import { describe, expect, it } from "vitest";
import type { FacteurPopularite, PopularitesCycle, ReferenceMenu } from "../modele/Composition";
import { formaterPopularite, populariteDuMets, populariteDuRepas, texteFacteurPopularite } from "./popularite";

const GRILLADE: ReferenceMenu = { id: "g", code: "GRILLADE", libelles: { "fr-CA": "Grillade", "en-CA": "Grill" }, estEnVigueur: true };
const POPULARITES: PopularitesCycle = { date: "2026-12-05", repas: [{ jour: 2, typeRepasId: "diner", dateReference: "2026-12-07",
  estimee: true, repli: false, observations: 24, facteurs: [],
  mets: [{ recetteId: "m1", typePlatId: "g", popularite: 61.8 }, { recetteId: "m2", typePlatId: null, popularite: null }] }] };

function facteur(source: FacteurPopularite["source"], retenu: boolean, ...valeurs: string[]): FacteurPopularite {
  return { source, retenu, valeurs };
}

describe("règles de la popularité prévue du cycle", () => {
  it("trouve la popularité d'un repas et de ses mets ; rien pour un repas, un mets ou des popularités absents", () => {
    // Act
    const repas = populariteDuRepas(POPULARITES, 2, "diner");

    // Assert
    expect(populariteDuMets(repas, "m1")).toBe(61.8);
    expect(populariteDuMets(repas, "m2")).toBeNull();
    expect(populariteDuMets(repas, "inconnu")).toBeNull();
    expect(populariteDuRepas(POPULARITES, 1, "diner")).toBeUndefined();
    expect(populariteDuRepas(undefined, 2, "diner")).toBeUndefined();
    expect(populariteDuMets(undefined, "m1")).toBeNull();
  });

  it("formate la popularité selon la langue", () => {
    // Act
    const textes = [formaterPopularite(30.9, "fr-CA"), formaterPopularite(30.94, "en-CA")];

    // Assert
    expect(textes).toEqual(["30,9 %", "30.9%"]);
  });

  it("écrit chaque facteur avec les mêmes clés que l'écran des recommandations", () => {
    // Act
    const textes = [facteur("AUTRES_CHOIX", true, "g", "x"), facteur("SAISON", false, "10-23", "01-19"),
      facteur("HISTORIQUE", true, "2025-12-05"), facteur("CONTINGENT", true), facteur("CEDULE", false, "14-7"),
      facteur("SITE", true, "s-1"), facteur("OBSERVATIONS", true)].map((element) => texteFacteurPopularite(element, [GRILLADE], "en-CA"));

    // Assert
    expect(textes).toEqual([
      { cle: "popularite.facteur.AUTRES_CHOIX.retenu", valeurs: { valeur: "Grill and x" } },
      { cle: "popularite.facteur.SAISON.relache", valeurs: { debut: "October 23", fin: "January 19" } },
      { cle: "popularite.facteur.HISTORIQUE.retenu", valeurs: { debut: "December 5, 2025", fin: "" } },
      { cle: "popularite.facteur.CONTINGENT.aucun", valeurs: { valeur: "" } },
      { cle: "popularite.facteur.CEDULE.relache", valeurs: { valeur: "14-7" } },
      { cle: "popularite.facteur.SITE.retenu", valeurs: { valeur: "s-1" } },
      { cle: "popularite.facteur.OBSERVATIONS.retenu", valeurs: { valeur: "" } },
    ]);
  });
});
