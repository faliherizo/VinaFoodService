import { describe, expect, it } from "vitest";
import type { FacteurPopularite } from "../modele/Popularite";
import type { TypePrevision } from "../modele/Prevision";
import {
  cleConfiguration, formaterJourDeLAnnee, formaterPourcentage, libelleConfiguration, texteFacteur,
} from "./popularite";

const TYPES: readonly TypePrevision[] = [
  { id: "g", code: "GRILLADE", libelles: { "fr-CA": "Grillade", "en-CA": "Grill" }, estEnVigueur: true },
  { id: "s", code: "SANTE", libelles: { "fr-CA": "Santé" }, estEnVigueur: true },
];

function facteur(source: FacteurPopularite["source"], retenu: boolean, ...valeurs: string[]): FacteurPopularite {
  return { source, retenu, valeurs };
}

describe("règles de la popularité", () => {
  it("formate un pourcentage décimal et un jour de l'année selon la langue", () => {
    // Act
    const textes = [formaterPourcentage(61.8, "fr-CA"), formaterPourcentage(38.25, "en-CA"), formaterJourDeLAnnee("02-29", "fr-CA"),
      formaterJourDeLAnnee("10-23", "en-CA")];

    // Assert
    expect(textes).toEqual(["61,8 %", "38.3%", "29 février", "October 23"]);
  });

  it("donne la même clé à une configuration quel que soit l'ordre, et la nomme par les libellés de ses types", () => {
    // Act
    const cles = [cleConfiguration(["s", "g"]), cleConfiguration(["g", "s"]), libelleConfiguration(["g", "s", "x"], TYPES, "en-CA")];

    // Assert
    expect(cles).toEqual(["g,s", "g,s", "Grill, Santé and x"]);
  });

  it("écrit chaque source retenue avec ses valeurs formatées", () => {
    // Act
    const textes = [facteur("AUTRES_CHOIX", true, "g", "s"), facteur("SAISON", true, "10-23", "01-19"),
      facteur("HISTORIQUE", true, "2025-12-05", "2026-12-04"), facteur("CONTINGENT", true, "Équipe A", "Équipe B"),
      facteur("CEDULE", true, "14-7"), facteur("SITE", true, "s-1"), facteur("OBSERVATIONS", true, "24")]
      .map((element) => texteFacteur(element, TYPES, "fr-CA"));

    // Assert
    expect(textes).toEqual([
      { cle: "popularite.facteur.AUTRES_CHOIX.retenu", valeurs: { valeur: "Grillade et Santé" } },
      { cle: "popularite.facteur.SAISON.retenu", valeurs: { debut: "23 octobre", fin: "19 janvier" } },
      { cle: "popularite.facteur.HISTORIQUE.retenu", valeurs: { debut: "5 décembre 2025", fin: "4 décembre 2026" } },
      { cle: "popularite.facteur.CONTINGENT.retenu", valeurs: { valeur: "Équipe A et Équipe B" } },
      { cle: "popularite.facteur.CEDULE.retenu", valeurs: { valeur: "14-7" } },
      { cle: "popularite.facteur.SITE.retenu", valeurs: { valeur: "s-1" } },
      { cle: "popularite.facteur.OBSERVATIONS.retenu", valeurs: { valeur: "24" } },
    ]);
  });

  it("dit un critère relâché, et « aucun » d'une liste retenue vide, sans valeur manquante inventée", () => {
    // Act
    const textes = [facteur("CONTINGENT", false, "Équipe A"), facteur("CONTINGENT", true), facteur("CEDULE", true),
      facteur("SAISON", false), facteur("OBSERVATIONS", false), facteur("SITE", true, "s-1")]
      .map((element) => texteFacteur(element, TYPES, "fr-CA").cle);

    // Assert
    expect(textes).toEqual(["popularite.facteur.CONTINGENT.relache", "popularite.facteur.CONTINGENT.aucun",
      "popularite.facteur.CEDULE.aucun", "popularite.facteur.SAISON.relache", "popularite.facteur.OBSERVATIONS.relache",
      "popularite.facteur.SITE.retenu"]);
  });

  it("rend des valeurs vides plutôt qu'une erreur quand une période ou un nombre manque", () => {
    // Act
    const textes = [texteFacteur(facteur("OBSERVATIONS", true), TYPES, "fr-CA"), texteFacteur(facteur("SAISON", false), TYPES, "fr-CA")];

    // Assert
    expect(textes[0]?.valeurs).toEqual({ valeur: "" });
    expect(Object.keys(textes[1]?.valeurs ?? {})).toEqual(["debut", "fin"]);
  });
});
