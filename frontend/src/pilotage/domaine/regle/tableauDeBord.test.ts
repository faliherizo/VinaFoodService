import { describe, expect, it } from "vitest";
import type { IndicateurTableau, TableauDeBordPilotage } from "../modele/TableauDeBord";
import { choixDemande, ecartRelatif, estProfil, periodiciteDuProfil, ventilation, versAdresse } from "./tableauDeBord";

const BASE: IndicateurTableau = { code: "PERTES", unite: "MONTANT", horizon: "PERIODE", disponible: true, motif: null,
  periode: { debut: "2026-12-01", fin: "2026-12-31" }, periodeComparee: null, nombreSites: 2, valeur: 12, valeurComparee: 8,
  partiel: false, facteurs: [], parSite: [], devise: null };

describe("tableauDeBord", () => {
  it("reconnaît les profils connus et leur périodicité", () => {
    // Act
    const connu = estProfil("DIRECTION");

    // Assert
    expect(connu).toBe(true);
    expect(estProfil("CUISINE")).toBe(false);
    expect(estProfil(null)).toBe(false);
    expect(periodiciteDuProfil("GESTIONNAIRE")).toBe("HEBDOMADAIRE");
  });

  it("lit le choix dans l'adresse et l'y réécrit", () => {
    // Arrange
    const adresse = new URLSearchParams("profil=TERRAIN&site=s-camp");

    // Act
    const choix = choixDemande((nom) => adresse.get(nom));

    // Assert
    expect(choix).toEqual({ profil: "TERRAIN", siteId: "s-camp" });
    expect(versAdresse(choix)).toEqual({ profil: "TERRAIN", site: "s-camp" });
    expect(choixDemande(() => "")).toEqual({ profil: null, siteId: null });
    expect(versAdresse({ profil: null, siteId: null })).toEqual({});
  });

  it("calcule l'écart relatif à la période comparée, sinon rien", () => {
    // Act
    const ecart = ecartRelatif(BASE);

    // Assert
    expect(ecart).toBe(50);
    expect(ecartRelatif({ ...BASE, valeurComparee: 0 })).toBeNull();
    expect(ecartRelatif({ ...BASE, valeurComparee: null })).toBeNull();
    expect(ecartRelatif({ ...BASE, valeur: null })).toBeNull();
  });

  it("ventile les indicateurs disponibles par site, sans les sites qui n'en comptent aucun", () => {
    // Arrange
    const tableau: TableauDeBordPilotage = { profil: "GESTIONNAIRE", profils: ["GESTIONNAIRE"], periode: BASE.periode, periodeComparee: null,
      siteId: null, sites: [{ id: "a", nom: "Camp" }, { id: "b", nom: "Cafétéria" }, { id: "c", nom: "Chantier" }],
      indicateurs: [{ ...BASE, parSite: [{ siteId: "a", nom: "Camp", valeur: 12 }] },
        { ...BASE, code: "COMMANDES_A_VALIDER", parSite: [{ siteId: "b", nom: "Cafétéria", valeur: 2 }] },
        { ...BASE, code: "VALEUR_INVENTAIRE", disponible: false, parSite: [{ siteId: "c", nom: "Chantier", valeur: 1 }] }],
      composition: null };

    // Act
    const { colonnes, lignes } = ventilation(tableau);

    // Assert
    expect(colonnes.map((colonne) => colonne.code)).toEqual(["PERTES", "COMMANDES_A_VALIDER"]);
    expect(lignes.map((ligne) => [ligne.siteId, ligne.nom, ligne.cellules.map((cellule) => [cellule.indicateur.code, cellule.valeur])]))
      .toEqual([["a", "Camp", [["PERTES", 12], ["COMMANDES_A_VALIDER", null]]], ["b", "Cafétéria", [["PERTES", null], ["COMMANDES_A_VALIDER", 2]]]]);
  });
});
