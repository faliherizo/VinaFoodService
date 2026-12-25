import { describe, expect, it } from "vitest";
import type { CoutPrevisionnel, GabaritMets, RepasCompose } from "../modele/Composition";
import { coutDuChoix, remplacements, varianteDe, variantesSaisies } from "./composition";

const GABARIT: GabaritMets = { recetteId: "saute", version: 2, composantes: [
  { rang: 1, prevue: { id: "lait", nom: "Lait" }, substituts: [{ id: "soya", nom: "Boisson de soya" }, { id: "avoine", nom: null }] },
  { rang: 3, prevue: { id: "farine", nom: "Farine" }, substituts: [{ id: "riz", nom: "Farine de riz" }] }] };
const REPAS: RepasCompose = { jour: 1, typeRepasId: "diner", choix: [], recommandes: [], variantes: [
  { recetteId: "soupe", substitutions: [] }, { recetteId: "saute", substitutions: [{ rang: 1, denreeId: "soya" }] }] };
const COUT: CoutPrevisionnel = { date: "2026-12-05", regle: "popularite-observee", cout: 4, estPartiel: false, moyenneParJour: 4,
  facteurs: { strategie: "popularite-observee", repasParPopularite: 1, repasPartsEgales: 0 }, metsIncomplets: [],
  jours: [{ jour: 1, cout: 4, estPartiel: false, repas: [{ typeRepasId: "diner", cout: 4, estPartiel: false, ponderation: "POPULARITE",
    choix: [{ recetteId: "saute", substitutions: [], coutParPortion: 4, estPartiel: false, cause: null, part: 1 }] }] }] };

describe("composition — variantes et coût par plat (VF-89)", () => {
  it("trouve le coût publié d'un plat servi", () => {
    // Arrange
    const attendu = COUT.jours[0]?.repas[0]?.choix[0];

    // Act
    const cout = coutDuChoix(COUT, 1, "diner", "saute");

    // Assert
    expect(cout).toBe(attendu);
  });

  it.each([[undefined, 1, "diner", "saute"], [COUT, 2, "diner", "saute"], [COUT, 1, "souper", "saute"], [COUT, 1, "diner", "soupe"]] as const)(
    "ne trouve aucun coût sans chiffrage, jour, repas ou plat correspondant (%#)", (cout, jour, typeRepasId, recetteId) => {
      // Arrange
      const chiffrage = cout;

      // Act
      const trouve = coutDuChoix(chiffrage, jour, typeRepasId, recetteId);

      // Assert
      expect(trouve).toBeUndefined();
    });

  it("rend la variante servie d'un mets", () => {
    // Arrange
    const repas = REPAS;

    // Act
    const servie = varianteDe(repas, "saute");

    // Assert
    expect(servie).toEqual({ recetteId: "saute", substitutions: [{ rang: 1, denreeId: "soya" }] });
  });

  it.each([[REPAS, "soupe"], [undefined, "saute"]] as const)("ne rend aucune variante sans substitution ou sans repas (%#)", (repas, recetteId) => {
    // Arrange
    const lu = repas;

    // Act
    const variante = varianteDe(lu, recetteId);

    // Assert
    expect(variante).toBeUndefined();
  });

  it("nomme chaque remplacement par la denrée servie et la denrée prévue du gabarit", () => {
    // Arrange
    const variante = { recetteId: "saute", substitutions: [{ rang: 1, denreeId: "soya" }, { rang: 3, denreeId: "inconnue" },
      { rang: 5, denreeId: "riz" }] };

    // Act
    const liste = remplacements(variante, GABARIT);

    // Assert
    expect(liste).toEqual([{ rang: 1, servie: "Boisson de soya", prevue: "Lait" }, { rang: 3, servie: null, prevue: "Farine" },
      { rang: 5, servie: null, prevue: null }]);
  });

  it("ne nomme rien sans gabarit lu", () => {
    // Arrange
    const variante = { recetteId: "saute", substitutions: [{ rang: 1, denreeId: "soya" }] };

    // Act
    const liste = remplacements(variante, undefined);

    // Assert
    expect(liste).toEqual([{ rang: 1, servie: null, prevue: null }]);
  });

  it("ne garde que les composantes servies autrement que prévu, par rang croissant", () => {
    // Arrange
    const choix = new Map([["saute", new Map([[3, "riz"], [1, "soya"]])], ["soupe", new Map([[1, "sel"]])],
      ["autre", new Map([[1, "lait"], [3, "farine"]])]]);
    const gabarits = [GABARIT, { ...GABARIT, recetteId: "autre" }];

    // Act
    const variantes = variantesSaisies(choix, gabarits);

    // Assert
    expect(variantes).toEqual([{ recetteId: "saute", substitutions: [{ rang: 1, denreeId: "soya" }, { rang: 3, denreeId: "riz" }] }]);
  });
});
