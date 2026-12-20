import { describe, expect, it } from "vitest";
import type { LignePropositionSaisie, Reference } from "../modele/Traiteur";
import {
  ajouterLigne, changerQuantite, decisionsPermises, enVigueur, instantLisible, libelleReference, LIGNES_MAXIMALES, momentLisible,
  montantLisible, nombrePages, ongletDemande, peutAnnuler, peutModifier, peutRetirerAvis, peutServir, retirerLigne,
} from "./traiteur";

const PAUSE: Reference = { id: "t-pause", code: "PAUSE_CAFE", libelles: { "fr-CA": "Pause-café", "en-CA": "Coffee break" }, estEnVigueur: true };
const RETIRE: Reference = { id: "t-retire", code: "RETIRE", libelles: {}, estEnVigueur: false };
const MUFFINS: LignePropositionSaisie = { nature: "METS", objetId: "m-muffins", nom: "Muffins", quantite: "18", uniteId: null };
const CAFE: LignePropositionSaisie = { nature: "DENREE", objetId: "d-cafe", nom: "Café", quantite: "1", uniteId: "u-kg" };

describe("règles du traiteur", () => {
  it.each([["acceptees", "acceptees"], ["refusees", "refusees"], ["aExaminer", "aExaminer"], ["inconnu", "aExaminer"], [null, "aExaminer"]])(
    "lit l'onglet %s comme %s", (valeur, attendu) => {
      // Act
      const onglet = ongletDemande(valeur);

      // Assert
      expect(onglet).toBe(attendu);
    });

  it("permet au résident de modifier une demande en examen ou dont une précision est demandée, seulement", () => {
    // Act
    const permis = (["SOUMISE", "PRECISION_DEMANDEE", "ACCEPTEE", "REFUSEE", "SERVIE", "ANNULEE"] as const).filter(peutModifier);

    // Assert
    expect(permis).toEqual(["SOUMISE", "PRECISION_DEMANDEE"]);
  });

  it("permet au résident d'annuler une demande tant qu'elle n'est ni refusée, ni servie, ni annulée", () => {
    // Act
    const permis = (["SOUMISE", "PRECISION_DEMANDEE", "ACCEPTEE", "REFUSEE", "SERVIE", "ANNULEE"] as const).filter(peutAnnuler);

    // Assert
    expect(permis).toEqual(["SOUMISE", "PRECISION_DEMANDEE", "ACCEPTEE"]);
  });

  it("ne permet de retirer l'adresse d'avis que d'une demande en cours qui en porte une", () => {
    // Act
    const permis = (["SOUMISE", "ACCEPTEE", "REFUSEE"] as const).filter((etat) => peutRetirerAvis(etat, "alex@exemple.test"));

    // Assert
    expect(permis).toEqual(["SOUMISE", "ACCEPTEE"]);
    expect(peutRetirerAvis("SOUMISE", null)).toBe(false);
  });

  it.each([["SOUMISE", ["ACCEPTER", "DEMANDER_PRECISION", "REFUSER"]], ["PRECISION_DEMANDEE", ["REFUSER"]], ["ACCEPTEE", []],
    ["REFUSEE", []]] as const)("permet au chef, en %s, les décisions %j", (etat, attendues) => {
    // Act
    const decisions = decisionsPermises(etat);

    // Assert
    expect(decisions).toEqual(attendues);
  });

  it("ne sert qu'une demande acceptée", () => {
    // Act
    const permis = (["SOUMISE", "ACCEPTEE", "SERVIE"] as const).filter(peutServir);

    // Assert
    expect(permis).toEqual(["ACCEPTEE"]);
  });

  it("ne propose que les valeurs en vigueur et nomme une valeur par sa langue, son code ou son identifiant", () => {
    // Act
    const proposees = enVigueur([PAUSE, RETIRE]);

    // Assert
    expect(proposees).toEqual([PAUSE]);
    expect(libelleReference([PAUSE, RETIRE], "t-pause", "en-CA")).toBe("Coffee break");
    expect(libelleReference([PAUSE, RETIRE], "t-retire", "fr-CA")).toBe("RETIRE");
    expect(libelleReference([PAUSE], "t-inconnu", "fr-CA")).toBe("t-inconnu");
    expect(libelleReference([PAUSE], null, "fr-CA")).toBe("");
  });

  it.each([[0, 10, 1], [10, 10, 1], [11, 10, 2]])("compte %i éléments par pages de %i en %i page(s)", (total, taille, attendu) => {
    // Act
    const pages = nombrePages(total, taille);

    // Assert
    expect(pages).toBe(attendu);
  });

  it("ajoute un article une seule fois", () => {
    // Act
    const lignes = ajouterLigne(ajouterLigne([MUFFINS], CAFE), { ...CAFE, quantite: "3" });

    // Assert
    expect(lignes).toEqual([MUFFINS, CAFE]);
  });

  it("n'ajoute rien à une proposition pleine", () => {
    // Arrange
    const pleine = Array.from({ length: LIGNES_MAXIMALES }, (_valeur, rang) => ({ ...MUFFINS, objetId: `m-${String(rang)}` }));

    // Act
    const lignes = ajouterLigne(pleine, CAFE);

    // Assert
    expect(lignes).toBe(pleine);
  });

  it("retire une ligne et change la quantité d'une autre", () => {
    // Act
    const lignes = changerQuantite(retirerLigne([MUFFINS, CAFE, { ...CAFE, objetId: "d-the", nom: "Thé" }], 1), 1, "2,5");

    // Assert
    expect(lignes).toEqual([MUFFINS, { ...CAFE, objetId: "d-the", nom: "Thé", quantite: "2,5" }]);
  });

  it("écrit le moment de la demande, l'instant et le montant selon la langue", () => {
    // Act
    const moment = momentLisible("2026-12-10", "10:00:00", "fr-CA");

    // Assert
    expect(moment).toMatch(/10 décembre 2026.*10 h 00/);
    expect(momentLisible("illisible", "10:00", "fr-CA")).toBe("illisible 10:00");
    expect(instantLisible("2026-12-03T14:12:00Z", "fr-CA")).toMatch(/3 décembre 2026/);
    expect(instantLisible("illisible", "fr-CA")).toBe("illisible");
    expect(montantLisible(61.2, "fr-CA")).toMatch(/61,20\s\$/);
  });
});
