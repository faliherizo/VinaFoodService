import { describe, expect, it } from "vitest";
import type { Fournisseur, ListePrix, References, Site } from "../modele/Tarification";
import {
  aExaminer, etatAffiche, formaterMontant, formaterPourcentage, formaterVariation, libelleFournisseur, libelleSite, nomFournisseur,
  nomSite,
} from "./formatage";

const FOURNISSEUR: Fournisseur = { id: "f-dn", code: "DISTRIBUTION-NORD", nom: "Distribution Nord" };
const SITE: Site = { id: "s-camp", code: "CAMP", nom: "Camp de démonstration" };
const REFERENCES: References = { fournisseurs: [FOURNISSEUR], sites: [SITE], perimetre: "TENANT" };

const LISTE: ListePrix = { id: "l", fournisseurId: "f-dn", enVigueurLe: "2026-11-02", finVigueur: null, source: "FICHIER",
  etat: "APPLIQUEE", nombreLignes: 2, enQuarantaine: 0, enErreur: 0, chargeeLe: "2026-11-01T10:00:00Z" };

/** Espaces insécables (fr-CA) ramenés à des espaces ordinaires, pour comparer le texte lu. */
function texte(valeur: string): string {
  return valeur.replace(/\s/g, " ");
}

describe("formatage des prix", () => {
  it.each([
    [89.5, "fr-CA", "89,50"],
    [113.9, "en-CA", "113.90"],
    [1.23456, "fr-CA", "1,2346"],
  ])("écrit le montant %s en %s avec 2 à 4 décimales", (montant, langue, attendu) => {
    // Act
    const resultat = formaterMontant(montant, langue);

    // Assert
    expect(resultat).toBe(attendu);
  });

  it.each([
    [27.3, "fr-CA", "+27,3 %"],
    [-4, "en-CA", "-4%"],
    [0, "fr-CA", "0 %"],
  ])("écrit la variation %s avec son signe en %s", (variation, langue, attendu) => {
    // Act
    const resultat = formaterVariation(variation, langue);

    // Assert
    expect(texte(resultat)).toBe(attendu);
  });

  it("écrit un pourcentage sans signe", () => {
    // Act
    const resultat = formaterPourcentage(25, "fr-CA");

    // Assert
    expect(texte(resultat)).toBe("25 %");
  });
});

describe("noms et libellés des références", () => {
  it("nomme le fournisseur et le site connus", () => {
    // Act
    const noms = [nomFournisseur(REFERENCES, "f-dn"), nomSite(REFERENCES, "s-camp")];

    // Assert
    expect(noms).toEqual(["Distribution Nord", "Camp de démonstration"]);
  });

  it("rend l'identifiant d'une référence inconnue", () => {
    // Act
    const noms = [nomFournisseur(REFERENCES, "f-x"), nomSite(REFERENCES, "s-x")];

    // Assert
    expect(noms).toEqual(["f-x", "s-x"]);
  });

  it("joint code et nom dans le libellé", () => {
    // Act
    const libelles = [libelleFournisseur(FOURNISSEUR), libelleSite(SITE)];

    // Assert
    expect(libelles).toEqual(["DISTRIBUTION-NORD — Distribution Nord", "CAMP — Camp de démonstration"]);
  });
});

describe("examen et état affiché", () => {
  it("compte les lignes en quarantaine et les listes rejetées, pas les listes en examen", () => {
    // Act
    const nombre = aExaminer({ lignesEnQuarantaine: 3, listesEnExamen: 2, listesRejetees: 1 });

    // Assert
    expect(nombre).toBe(4);
  });

  it.each([
    [LISTE, "APPLIQUEE"],
    [{ ...LISTE, finVigueur: "2026-11-29" }, "REMPLACEE"],
    [{ ...LISTE, etat: "EN_EXAMEN" as const, finVigueur: "2026-11-29" }, "EN_EXAMEN"],
    [{ ...LISTE, etat: "REJETEE" as const }, "REJETEE"],
  ])("affiche l'état %# de la liste", (liste, attendu) => {
    // Act
    const etat = etatAffiche(liste);

    // Assert
    expect(etat).toBe(attendu);
  });
});
