import { describe, expect, it } from "vitest";
import { VALIDATION_VIERGE, type Regle, type RepasCompose, type ValidationCycle } from "../modele/Composition";
import { LIGNEE_PREMIERE, recoitUneNouvelleVersion } from "../modele/Cycle";
import { commentaireDeCellule, nomDeLaPersonne, recommandesEcartes, saisieDe } from "./composition";

const REPAS: RepasCompose = { jour: 1, typeRepasId: "diner", choix: [], variantes: [], recommandes: ["saute", "soupe"] };
const RETOURNEE: ValidationCycle = { ...VALIDATION_VIERGE, commentaires: [{ jour: 1, typeRepasId: "diner", commentaire: "Plus de légumes" }] };
const REGLE: Regle = { id: "r", typeSiteId: "camp", strategie: "repetition", severite: "BLOQUANTE", estActive: true, version: 1,
  parametres: { familles: [], accords: [], seuil: null, typesRepas: [], typesPlat: [] } };

describe("versions et retours des cycles (VF-90)", () => {
  it.each([
    ["APPROUVE", null, true],
    ["APPROUVE", "suivante", false],
    ["REMPLACE", null, false],
    ["BROUILLON", null, false],
  ] as const)("un cycle %s dont la suivante est %s reçoit une nouvelle version : %s", (etat, suivanteId, attendu) => {
    // Arrange
    const cycle = { etat, lignee: { ...LIGNEE_PREMIERE, suivanteId } };

    // Act
    const recoit = recoitUneNouvelleVersion(cycle);

    // Assert
    expect(recoit).toBe(attendu);
  });

  it("trouve le commentaire du retour de la cellule", () => {
    // Arrange
    const validation = RETOURNEE;

    // Act
    const commentaire = commentaireDeCellule(validation, 1, "diner");

    // Assert
    expect(commentaire?.commentaire).toBe("Plus de légumes");
  });

  it("ne trouve aucun commentaire dans une autre cellule", () => {
    // Arrange
    const validation = RETOURNEE;

    // Act
    const commentaire = commentaireDeCellule(validation, 1, "souper");

    // Assert
    expect(commentaire).toBeUndefined();
  });

  it("nomme les mets recommandés que les nouveaux choix écartent", () => {
    // Arrange
    const choix = ["soupe", "pates"];

    // Act
    const ecartes = recommandesEcartes(REPAS, choix);

    // Assert
    expect(ecartes).toEqual(["saute"]);
  });

  it("n'écarte aucun mets recommandé d'un repas encore vide", () => {
    // Arrange
    const choix = ["pates"];

    // Act
    const ecartes = recommandesEcartes(undefined, choix);

    // Assert
    expect(ecartes).toEqual([]);
  });

  it.each([
    ["Marie Tremblay", "Marie Tremblay"],
    [null, "sujet-1"],
  ])("nomme la personne %s, à défaut par son sujet", (nom, attendu) => {
    // Arrange
    const sujet = "sujet-1";

    // Act
    const affiche = nomDeLaPersonne(sujet, nom);

    // Assert
    expect(affiche).toBe(attendu);
  });

  it("reprend la portée d'une règle enregistrée dans sa saisie", () => {
    // Arrange
    const regle = REGLE;

    // Act
    const saisie = saisieDe(regle, "repetition");

    // Assert
    expect(saisie.typeSiteId).toBe("camp");
  });
});
