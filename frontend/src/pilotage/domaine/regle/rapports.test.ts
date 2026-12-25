import { describe, expect, it } from "vitest";
import type { LigneRapport, Periodicite, RapportCouts } from "../modele/Rapport";
import {
  aDesDonnees, axesDu, colonnesSimples, compareUnCoutUnitaire, descripteurPeriode, jourIso, largeurBarre, mesureDu, parametresDemandes,
  parametresParDefaut, signe, valeurComparee, versRecherche,
} from "./rapports";
import { REFERENCES_PILOTAGE } from "../../../test/PilotageMemoire";

const LIGNE: LigneRapport = { cle: "s", libelle: "Camp", montantA: 100, montantB: null, ecart: null, ecartPourcentage: null, quantiteA: 10,
  quantiteB: null, coutUnitaireA: 10, coutUnitaireB: null, ecartMoyenne: 0, partielA: false, partielB: false, attribution: null };
const COMPAREE: LigneRapport = { ...LIGNE, montantB: 150, coutUnitaireB: 12 };

function rapport(elements: readonly LigneRapport[]): RapportCouts {
  return { lignes: { elements, page: 1, totalPages: 1 } } as unknown as RapportCouts;
}

describe("règles des rapports de coûts", () => {
  it("propose la comparaison mensuelle des deux mois révolus, par site, même en janvier", () => {
    // Act
    const parametres = parametresParDefaut(new Date(2027, 0, 15));

    // Assert
    expect(parametres).toEqual({ rapport: "SERVI", periodicite: "MENSUELLE", periodeA: "2026-11-01", periodeB: "2026-12-01", axe: "SITE",
      siteId: "" });
  });

  it("écrit un jour civil local", () => {
    // Act
    const jour = jourIso(new Date(2026, 8, 5));

    // Assert
    expect(jour).toBe("2026-09-05");
  });

  it.each([["rapport=PERTES"], ["periodeA="]])("ne demande aucun rapport sans période A (%s)", (recherche) => {
    // Arrange
    const adresse = new URLSearchParams(recherche);

    // Act
    const parametres = parametresDemandes((nom) => adresse.get(nom));

    // Assert
    expect(parametres).toBeNull();
  });

  it("lit les paramètres de l'adresse", () => {
    // Arrange
    const adresse = new URLSearchParams("rapport=PERTES&periodicite=ANNUELLE&periodeA=2026-01-01&periodeB=2025-01-01&axe=MENU&siteId=s");

    // Act
    const parametres = parametresDemandes((nom) => adresse.get(nom));

    // Assert
    expect(parametres).toEqual({ rapport: "PERTES", periodicite: "ANNUELLE", periodeA: "2026-01-01", periodeB: "2025-01-01", axe: "MENU",
      siteId: "s" });
  });

  it("remplace une valeur inconnue par celle par défaut", () => {
    // Arrange
    const adresse = new URLSearchParams("rapport=X&periodicite=Y&periodeA=2026-01-01&axe=Z");

    // Act
    const parametres = parametresDemandes((nom) => adresse.get(nom));

    // Assert
    expect(parametres).toEqual({ rapport: "SERVI", periodicite: "MENSUELLE", periodeA: "2026-01-01", periodeB: "", axe: "SITE", siteId: "" });
  });

  it("omet les paramètres vides de la recherche", () => {
    // Act
    const recherche = versRecherche({ rapport: "SERVI", periodicite: "MENSUELLE", periodeA: "2026-10-01", periodeB: "", axe: "SITE",
      siteId: "" });

    // Assert
    expect(recherche).toEqual({ rapport: "SERVI", periodicite: "MENSUELLE", periodeA: "2026-10-01", axe: "SITE" });
  });

  it.each([[[LIGNE], true], [[], false]])("dit si le rapport a des lignes (%#)", (lignes, attendu) => {
    // Act
    const donnees = aDesDonnees(rapport(lignes));

    // Assert
    expect(donnees).toBe(attendu);
  });

  it.each([[0.28, "plus"], [-0.05, "moins"], [0, "nul"]])("nomme le sens de %s", (valeur, attendu) => {
    // Act
    const sens = signe(valeur);

    // Assert
    expect(sens).toBe(attendu);
  });

  it.each([
    ["SERVI", LIGNE, 10], ["SERVI", COMPAREE, 12], ["PERTES", LIGNE, 100], ["PERTES", COMPAREE, 150],
  ] as const)("compare le coût par portion des portions servies, la valeur des pertes, période B si comparée (%s, %#)",
    (type, ligne, attendue) => {
      // Act
      const valeur = valeurComparee(type, ligne);

      // Assert
      expect(valeur).toBe(attendue);
    });

  it.each([[5, 10, 50], [20, 10, 100], [null, 10, 0], [-1, 10, 0], [5, 0, 0]])("borne la barre de %s sur %s à %s %%",
    (valeur, maximum, attendue) => {
      // Act
      const largeur = largeurBarre(valeur, maximum);

      // Assert
      expect(largeur).toBe(attendue);
    });

  it.each([
    ["QUOTIDIENNE", "2026-10-01", { cle: "jour", date: "2026-10-01" }],
    ["HEBDOMADAIRE", "2026-10-01", { cle: "semaine", date: "2026-10-01" }],
    ["MENSUELLE", "2026-10-01", { cle: "mois", date: "2026-10-01" }],
    ["TRIMESTRIELLE", "2026-10-01", { cle: "trimestre", numero: 4, annee: "2026" }],
    ["TRIMESTRIELLE", "2026-01-01", { cle: "trimestre", numero: 1, annee: "2026" }],
    ["ANNUELLE", "2026-01-01", { cle: "annee", annee: "2026" }],
  ] as const)("désigne la période %s qui commence le %s", (periodicite: Periodicite, debut, attendu) => {
    // Act
    const descripteur = descripteurPeriode(periodicite, { debut, fin: "2026-12-31" });

    // Assert
    expect(descripteur).toEqual(attendu);
  });

  it("compare un coût unitaire pour les portions servies et le coût par convive, un montant sinon (VF-51)", () => {
    // Act
    const comparees = (["SERVI", "PERTES", "ACHATS", "VALEUR_INVENTAIRE", "COUT_CONVIVE"] as const)
      .map((type) => [compareUnCoutUnitaire(type), valeurComparee(type, COMPAREE), valeurComparee(type, LIGNE)]);

    // Assert
    expect(comparees).toEqual([[true, 12, 10], [false, 150, 100], [false, 150, 100], [false, 150, 100], [true, 12, 10]]);
  });

  it("nomme ce que compte la quantité de chaque rapport, et les colonnes qui en découlent (VF-51)", () => {
    // Act
    const mesures = (["SERVI", "PERTES", "ACHATS", "VALEUR_INVENTAIRE", "COUT_CONVIVE"] as const).map(mesureDu);

    // Assert
    expect(mesures).toEqual(["portions", "portions", "aucune", "aucune", "presences"]);
    expect(colonnesSimples("SERVI")).toEqual(["montant", "portions", "coutUnitaire", "ecartMoyenne"]);
    expect(colonnesSimples("COUT_CONVIVE")).toEqual(["montant", "presences", "coutParConvive", "ecartMoyenne"]);
    expect(colonnesSimples("ACHATS")).toEqual(["montant"]);
  });

  it("n'offre pour un rapport que ses axes admis parmi ceux des références (VF-51)", () => {
    // Arrange
    const sansOrganisation = { ...REFERENCES_PILOTAGE, axes: REFERENCES_PILOTAGE.axes.filter((axe) => axe !== "ORGANISATION") };

    // Act
    const achats = axesDu(sansOrganisation, "ACHATS");

    // Assert
    expect(achats).toEqual(["RECETTE", "SITE", "PRESTATAIRE", "FOURNISSEUR", "FAMILLE"]);
  });

  it("n'offre la cause et la catégorie qu'au rapport des pertes (VF-98)", () => {
    // Act
    const pertes = axesDu(REFERENCES_PILOTAGE, "PERTES");

    // Assert
    expect(pertes).toEqual(["RECETTE", "MENU", "SITE", "PRESTATAIRE", "ORGANISATION", "CAUSE", "CATEGORIE"]);
  });

  it("n'offre ni la cause ni la catégorie aux portions servies (VF-98)", () => {
    // Act
    const servi = axesDu(REFERENCES_PILOTAGE, "SERVI");

    // Assert
    expect(servi).not.toContain("CAUSE");
    expect(servi).not.toContain("CATEGORIE");
  });

  it("n'offre à la valeur de l'inventaire que les axes d'un site (VF-51)", () => {
    // Act
    const valeur = axesDu(REFERENCES_PILOTAGE, "VALEUR_INVENTAIRE");

    // Assert
    expect(valeur).toEqual(["SITE", "PRESTATAIRE", "ORGANISATION"]);
  });

  it("n'offre aucun axe à un rapport inconnu du client", () => {
    // Act
    const axes = axesDu(REFERENCES_PILOTAGE, "INCONNU");

    // Assert
    expect(axes).toEqual([]);
  });
});
