import { describe, expect, it } from "vitest";
import type { Controles, ReferenceMenu, ReferencesMenu, Regle } from "../modele/Composition";
import {
  celluleId, deplacer, estNonConforme, fenetre, joursAffiches, libelleDe, nomsDesMets, premierJourAffichant, repasDe, saisieDe, typesAffiches,
  valeurDuFacteur,
} from "./composition";

const CONTROLES: Controles = { date: "2026-11-02", reglesFigeesLe: null, estBloquant: false, regles: [
  { regleId: "r", strategie: "non-redondance", severite: "AVERTISSEMENT", statut: "NON_CONFORME",
    violations: [{ jour: 1, typeRepasId: "diner", mets: ["a", "b"], facteurs: [{ code: "famille", valeur: "poulet" }] }], facteurs: [] },
] };
const VOLAILLE: ReferenceMenu = { id: "volaille", code: "VOL", libelles: { "fr-CA": "Volaille", "en-CA": "Poultry" }, estEnVigueur: true };
const DINER: ReferenceMenu = { id: "diner", code: "DIN", libelles: { "fr-CA": "Dîner" }, estEnVigueur: true };
const REFERENCES: ReferencesMenu = { typesSite: [], typesRepas: [DINER], familles: [VOLAILLE],
  typesPlat: [{ id: "soupe", code: "SOU", libelles: { "fr-CA": "Soupe" }, estEnVigueur: true }] };
const REGLE: Regle = { id: "r1", typeSiteId: null, strategie: "repetition", severite: "BLOQUANTE", estActive: false, version: 2,
  parametres: { familles: ["volaille"], accords: [], seuil: 3, typesRepas: ["diner"], typesPlat: [] } };

describe("composition", () => {
  it.each([[390, 1], [768, 3], [1280, 7]])("affiche à %i px %i jours à la fois", (largeur, attendus) => {
    // Act
    const nombre = joursAffiches(largeur);

    // Assert
    expect(nombre).toBe(attendus);
  });

  it("borne la fenêtre de jours à la durée du cycle", () => {
    // Act
    const jours = fenetre(12, 7, 14);

    // Assert
    expect(jours).toEqual([12, 13, 14]);
  });

  it("rend une fenêtre vide au-delà de la durée", () => {
    // Act
    const jours = fenetre(15, 7, 14);

    // Assert
    expect(jours).toEqual([]);
  });

  it("monte un choix d'un rang", () => {
    // Act
    const liste = deplacer(["a", "b", "c"], 2, -1);

    // Assert
    expect(liste).toEqual(["a", "c", "b"]);
  });

  it.each([[0, -1], [2, 1], [5, -1], [-1, 1]])("laisse la liste inchangée hors des bornes (rang %i, pas %i)", (rang, pas) => {
    // Act
    const liste = deplacer(["a", "b", "c"], rang, pas);

    // Assert
    expect(liste).toEqual(["a", "b", "c"]);
  });

  it("trouve le repas d'un jour et d'un type", () => {
    // Act
    const repas = repasDe([{ variantes: [], recommandes: [], jour: 2, typeRepasId: "souper", choix: [] }], 2, "souper");

    // Assert
    expect(repas).toEqual({ jour: 2, typeRepasId: "souper", choix: [], variantes: [], recommandes: [] });
  });

  it.each([[1, "diner", true], [1, "souper", false], [2, "diner", false]])("signale le repas du jour %i (%s) : %s", (jour, type, attendu) => {
    // Act
    const signale = estNonConforme(CONTROLES, jour, type);

    // Assert
    expect(signale).toBe(attendu);
  });

  it("ne signale rien sans contrôle", () => {
    // Act
    const signale = estNonConforme(undefined, 1, "diner");

    // Assert
    expect(signale).toBe(false);
  });

  it.each([["en-CA", "Poultry"], ["es", "Volaille"]])("nomme une référence en %s, sinon en langue de référence", (langue, attendu) => {
    // Act
    const libelle = libelleDe([VOLAILLE], "volaille", langue);

    // Assert
    expect(libelle).toBe(attendu);
  });

  it("rend l'identifiant d'une référence qui n'est plus dans la liste lue", () => {
    // Act
    const libelle = libelleDe([VOLAILLE], "disparue", "fr-CA");

    // Assert
    expect(libelle).toBe("disparue");
  });

  it.each([
    ["famille", "volaille", "Volaille"], ["famillePremiere", "volaille", "Volaille"], ["familleSeconde", "volaille", "Volaille"],
    ["typePlatManquant", "soupe", "Soupe"], ["jours", "3", "3"], ["popularitePrevue", "12.5", "12,5\u00a0%"],
  ])("rend lisible le facteur %s", (code, valeur, attendu) => {
    // Act
    const lisible = valeurDuFacteur({ code, valeur }, REFERENCES, "fr-CA");

    // Assert
    expect(lisible).toBe(attendu);
  });

  it("affiche les types en vigueur et ceux qui servent encore un repas du cycle", () => {
    // Arrange
    const retire = { ...DINER, id: "collation", estEnVigueur: false };
    const oublie = { ...DINER, id: "brunch", estEnVigueur: false };

    // Act
    const types = typesAffiches([DINER, retire, oublie], [{ variantes: [], recommandes: [], jour: 1, typeRepasId: "collation", choix: [] }]);

    // Assert
    expect(types.map((type) => type.id)).toEqual(["diner", "collation"]);
  });

  it("nomme les mets servis, sauf ceux sans version active", () => {
    // Act
    const noms = nomsDesMets([{ variantes: [], recommandes: [], jour: 1, typeRepasId: "diner", choix: [
      { id: "m1", nom: "Pâté chinois", typePlatId: null, estActif: true },
      { id: "m2", nom: null, typePlatId: null, estActif: false },
    ] }]);

    // Assert
    expect([...noms]).toEqual([["m1", "Pâté chinois"]]);
  });

  it("identifie la cellule d'un repas", () => {
    // Act
    const id = celluleId(4, "diner");

    // Assert
    expect(id).toBe("repas-4-diner");
  });

  it.each([[1, 7, 1], [7, 7, 1], [8, 7, 8], [5, 3, 4], [5, 1, 5]])("place le jour %i (fenêtre de %i) dans la fenêtre du jour %i", (jour, nombre, attendu) => {
    // Act
    const premier = premierJourAffichant(jour, nombre);

    // Assert
    expect(premier).toBe(attendu);
  });

  it("prépare une saisie vierge sur la stratégie offerte", () => {
    // Act
    const saisie = saisieDe(undefined, "repetition");

    // Assert
    expect(saisie).toEqual({ strategie: "repetition", familles: [], accords: [], seuil: "", typesRepas: [], typesPlat: [],
      severite: "AVERTISSEMENT", estActive: true, typeSiteId: "" });
  });

  it("reprend la saisie d'une règle enregistrée, seuil écrit", () => {
    // Act
    const saisie = saisieDe(REGLE, "harmonie");

    // Assert
    expect(saisie).toEqual({ strategie: "repetition", familles: ["volaille"], accords: [], seuil: "3", typesRepas: ["diner"], typesPlat: [],
      severite: "BLOQUANTE", estActive: false, typeSiteId: "" });
  });

  it("reprend un seuil absent comme une saisie vide", () => {
    // Act
    const saisie = saisieDe({ ...REGLE, parametres: { ...REGLE.parametres, seuil: null } }, "harmonie");

    // Assert
    expect(saisie.seuil).toBe("");
  });
});
