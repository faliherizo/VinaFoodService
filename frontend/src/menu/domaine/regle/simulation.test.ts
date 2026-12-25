import { describe, expect, it } from "vitest";
import { VALIDATION_VIERGE } from "../modele/Composition";
import { LIGNEE_PREMIERE, type Cycle } from "../modele/Cycle";
import type { Simulation } from "../modele/Simulation";
import {
  applicationDe, basculerSelection, changerMode, changerNature, decimalesDe, estApplicable, estComparable, estMonetaire, formaterEcart, formaterIndicateur,
  indicateurDe, metsDuCycle, nomDuScenario, sensEcart, texteFacteurSimulation, variationVierge,
} from "./simulation";

const SIMULATION: Simulation = { cycleId: "c", version: 2, etat: "BROUILLON", modifiable: true, du: "2026-12-07", au: "2026-12-13", jours: 7,
  calculeLe: "2026-12-06T14:00:00Z", montantsVisibles: true,
  partiels: { coutReference: false, coutScenario: false, achatsReference: false, achatsScenario: false },
  scenario: { id: "s", nom: "Sauté", du: "2026-12-07", jours: 7, variations: 1, creePar: "conseillere", creeLe: "2026-12-06T13:00:00Z" },
  indicateurs: [], mets: [], denrees: [], facteurs: [],
  variations: [{ rang: 1, nature: "remplacement", repasTouches: 2, mode: null, valeur: null, contingentId: null, remplaceId: "a",
    proposeId: "b", denreeId: null, metsId: null }], contingents: [] };

describe("Règles de la simulation (VF-20, ADR 0151)", () => {
  it("crée une variation vierge en absolu et ne garde que la valeur quand la nature change", () => {
    // Arrange
    const saisie = { ...variationVierge("v1", "remplacement"), valeur: "12", remplaceId: "a", proposeId: "b" };

    // Act
    const changee = changerNature(saisie, "prix");

    // Assert
    expect(changee).toEqual({ cle: "v1", nature: "prix", mode: "ABSOLU", valeur: "12", contingentId: "", remplaceId: "", proposeId: "", denreeId: "",
      metsId: "" });
    expect(changerMode(changee, "POURCENTAGE").mode).toBe("POURCENTAGE");
  });

  it("distingue les montants et leurs décimales", () => {
    // Act
    const decimales = ["COUVERTS", "PORTIONS", "PERTES_PORTIONS", "COUT_TOTAL"].map(decimalesDe);

    // Assert
    expect(decimales).toEqual([0, 1, 1, 2]);
    expect(estMonetaire("ACHATS_VALEUR")).toBe(true);
    expect(estMonetaire("COUVERTS")).toBe(false);
  });

  it("écrit le sens de l'écart", () => {
    // Act
    const sens = [3, -0.5, 0].map(sensEcart);

    // Assert
    expect(sens).toEqual(["hausse", "baisse", "stable"]);
  });

  it("coche au plus trois scénarios et décoche un scénario coché", () => {
    // Arrange
    const trois = ["a", "b", "c"];

    // Act
    const quatre = basculerSelection(trois, "d");

    // Assert
    expect(quatre).toEqual(trois);
    expect(basculerSelection(trois, "b")).toEqual(["a", "c"]);
    expect(basculerSelection(["a"], "b")).toEqual(["a", "b"]);
  });

  it("compare de deux à trois scénarios", () => {
    // Act
    const comparables = [[], ["a"], ["a", "b"], ["a", "b", "c"], ["a", "b", "c", "d"]].map(estComparable);

    // Assert
    expect(comparables).toEqual([false, false, true, true, false]);
  });

  it("n'applique qu'un scénario enregistré qui remplace un mets d'un cycle modifiable", () => {
    // Act
    const applicable = estApplicable(SIMULATION);

    // Assert
    expect(applicable).toBe(true);
    expect(estApplicable({ ...SIMULATION, modifiable: false })).toBe(false);
    expect(estApplicable({ ...SIMULATION, scenario: null })).toBe(false);
    expect(estApplicable({ ...SIMULATION, variations: SIMULATION.variations.map((variation) => ({ ...variation, nature: "presences" })) })).toBe(false);
  });

  it("décrit l'application d'un scénario relu, ou rien quand il ne s'applique pas", () => {
    // Act
    const application = applicationDe(SIMULATION);

    // Assert
    expect(application).toEqual({ cycleId: "c", scenarioId: "s", nom: "Sauté", version: 2 });
    expect(applicationDe({ ...SIMULATION, scenario: null })).toBeNull();
    expect(applicationDe({ ...SIMULATION, modifiable: false })).toBeNull();
  });

  it("lit un indicateur publié, et zéro pour un indicateur absent", () => {
    // Arrange
    const couverts = { code: "COUVERTS", reference: 30, scenario: 40, ecart: 10, effets: [] };

    // Act
    const lus = [indicateurDe({ ...SIMULATION, indicateurs: [couverts] }, "COUVERTS"), indicateurDe(SIMULATION, "COUT_TOTAL")];

    // Assert
    expect(lus).toEqual([couverts, { code: "COUT_TOTAL", reference: 0, scenario: 0, ecart: 0, effets: [] }]);
  });

  it("nomme le scénario relu, et rien pour une simulation libre", () => {
    // Act
    const noms = [nomDuScenario(SIMULATION), nomDuScenario({ ...SIMULATION, scenario: null })];

    // Assert
    expect(noms).toEqual(["Sauté", ""]);
  });

  it("liste une fois chaque mets du cycle, par ordre alphabétique, nommé par son identifiant à défaut de nom", () => {
    // Arrange
    const cycle: Cycle = { id: "c", lignee: LIGNEE_PREMIERE, siteId: "s", nom: "Hiver", dureeJours: 7, debut: "2026-12-07", etat: "BROUILLON", exceptions: [],
      version: 1, validation: VALIDATION_VIERGE, repas: [
        { variantes: [], recommandes: [], jour: 1, typeRepasId: "t", choix: [{ id: "m2", nom: "Sauté", typePlatId: null, estActif: true },
          { id: "m1", nom: "Riz", typePlatId: null, estActif: true }] },
        { variantes: [], recommandes: [], jour: 2, typeRepasId: "t", choix: [{ id: "m2", nom: "Sauté", typePlatId: null, estActif: true },
          { id: "m0", nom: null, typePlatId: null, estActif: true }] }] };

    // Act
    const mets = metsDuCycle(cycle);

    // Assert
    expect(mets).toEqual([{ id: "m0", nom: "m0" }, { id: "m1", nom: "Riz" }, { id: "m2", nom: "Sauté" }]);
    expect(metsDuCycle(undefined)).toEqual([]);
  });

  it("écrit les facteurs selon la langue : codes à traduire, date, pourcentage et nombre", () => {
    // Act
    const textes = [{ code: "repartition", valeur: "parts-egales" }, { code: "datePrix", valeur: "2026-12-07" },
      { code: "tauxPertesSite", valeur: "0.0833" }, { code: "repasSimules", valeur: "1200" }, { code: "strategieInconnue", valeur: "abc" },
      { code: "metsInconnus", valeur: "" }].map((facteur) => texteFacteurSimulation(facteur, "fr-CA"));

    // Assert
    expect(textes.map((texte) => [texte.valeur, texte.estCode])).toEqual([["parts-egales", true], ["7 décembre 2026", false],
      ["8,33\u00a0%", false], ["1\u00a0200", false], ["abc", false], ["", false]]);
    expect(textes[0]?.cle).toBe("menu.simulation.facteurs.repartition");
  });

  it("formate les indicateurs et leurs écarts signés", () => {
    // Act
    const textes = [formaterIndicateur("COUVERTS", 30, "fr-CA"), formaterIndicateur("PORTIONS", 2.75, "fr-CA"),
      formaterEcart("COUT_TOTAL", 16, "fr-CA"), formaterEcart("COUVERTS", -2, "fr-CA"), formaterEcart("COUVERTS", 0, "fr-CA")];

    // Assert
    expect(textes).toEqual(["30", "2,8", "+16,00\u00a0$", "\u22122", "0"]);
  });
});
