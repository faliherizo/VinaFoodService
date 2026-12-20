import { describe, expect, it } from "vitest";
import { basculer, deplacer, ordreInitial } from "./ordreIndicateurs";

const DISPONIBLES = ["PRESENCES", "COMMANDES", "ALERTES", "BUDGET"];

describe("ordre des indicateurs d'un profil (VF-56)", () => {
  it("part de l'ordre du profil, puis des autres indicateurs offerts, et écarte un indicateur retiré de la plateforme", () => {
    // Act
    const ordre = ordreInitial(DISPONIBLES, ["BUDGET", "RETIRE", "PRESENCES"]);

    // Assert
    expect(ordre).toEqual({ retenus: ["BUDGET", "PRESENCES"], autres: ["COMMANDES", "ALERTES"] });
  });

  it("monte un indicateur d'un cran sans toucher à l'ordre reçu", () => {
    // Arrange
    const retenus = ["BUDGET", "PRESENCES", "ALERTES"];

    // Act
    const monte = deplacer(retenus, 2, -1);

    // Assert
    expect(monte).toEqual(["BUDGET", "ALERTES", "PRESENCES"]);
    expect(retenus).toEqual(["BUDGET", "PRESENCES", "ALERTES"]);
  });

  it("descend un indicateur d'un cran", () => {
    // Act
    const descendu = deplacer(["BUDGET", "PRESENCES", "ALERTES"], 0, 1);

    // Assert
    expect(descendu).toEqual(["PRESENCES", "BUDGET", "ALERTES"]);
  });

  it.each([[0, -1], [2, 1], [-1, 1], [3, -1]] as const)("garde l'ordre hors des bornes (rang %i, écart %i)", (rang, ecart) => {
    // Arrange
    const retenus = ["BUDGET", "PRESENCES", "ALERTES"];

    // Act
    const resultat = deplacer(retenus, rang, ecart);

    // Assert
    expect(resultat).toBe(retenus);
  });

  it("ajoute en fin d'ordre l'indicateur coché", () => {
    // Arrange
    const ordre = ordreInitial(DISPONIBLES, ["BUDGET"]);

    // Act
    const resultat = basculer(DISPONIBLES, ordre, "ALERTES");

    // Assert
    expect(resultat).toEqual({ retenus: ["BUDGET", "ALERTES"], autres: ["PRESENCES", "COMMANDES"] });
  });

  it("remet l'indicateur décoché parmi les autres, dans l'ordre de la plateforme", () => {
    // Arrange
    const ordre = ordreInitial(DISPONIBLES, ["BUDGET", "PRESENCES"]);

    // Act
    const resultat = basculer(DISPONIBLES, ordre, "PRESENCES");

    // Assert
    expect(resultat).toEqual({ retenus: ["BUDGET"], autres: ["PRESENCES", "COMMANDES", "ALERTES"] });
  });
});
