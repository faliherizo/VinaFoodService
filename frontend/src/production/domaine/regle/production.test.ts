import { describe, expect, it } from "vitest";
import type { JourneeProduction, LigneProduction } from "../modele/Production";
import {
  decalerJour, ecartPourcentage, enVigueur, estAjustee, heureLocale, jourCivil, libelleReference, limiteParDefaut, lignesDuRepas,
  montant, motifExige, produiteDuMets, registreDemande, versSaisie,
} from "./production";

const LIGNE: LigneProduction = { id: "p1", typeRepasId: "diner", recetteId: "pate", nomMets: "Pâté chinois", planifiee: 62, produite: 60,
  servie: null, ecartPourcentage: -3, motifEcart: null, etat: "PRODUIT", saisiePar: "chef", saisieLe: "2026-12-03T17:00:00Z" };
const JOURNEE: JourneeProduction = { siteId: "s", jour: "2026-12-03", seuilEcartPourcentage: 10, productions: [LIGNE,
  { ...LIGNE, id: "p2", typeRepasId: "souper", produite: 20 }, { ...LIGNE, id: "p3", recetteId: "chili", produite: null }] };
const REFERENCES = [{ id: "r1", code: "DINER", libelles: { "fr-CA": "Dîner", "en-CA": "Lunch" }, estEnVigueur: true },
  { id: "r2", code: "VIEUX", libelles: {}, estEnVigueur: false }];

describe("règles de la production", () => {
  it("décale un jour ISO sans effet d'heure avancée", () => {
    // Act
    const jour = decalerJour("2026-03-07", 2);

    // Assert
    expect(jour).toBe("2026-03-09");
  });

  it("rend le jour civil local d'un instant", () => {
    // Act
    const jour = jourCivil(new Date(2026, 0, 5, 23, 30));

    // Assert
    expect(jour).toBe("2026-01-05");
  });

  it.each([["pertes", "pertes"], ["surplus", "surplus"], ["congelation", "surplus"], [null, "surplus"]])(
    "lit le registre %s de l'adresse comme %s", (valeur, attendu) => {
      // Act
      const registre = registreDemande(valeur);

      // Assert
      expect(registre).toBe(attendu);
    });

  it("ne propose que les valeurs en vigueur et libelle une valeur, retirée comprise", () => {
    // Act
    const proposees = enVigueur(REFERENCES);

    // Assert
    expect(proposees.map((reference) => reference.id)).toEqual(["r1"]);
    expect(libelleReference(REFERENCES, "r1", "en-CA")).toBe("Lunch");
    expect(libelleReference(REFERENCES, "r2", "fr-CA")).toBe("VIEUX");
    expect(libelleReference(REFERENCES, "inconnu", "fr-CA")).toBe("inconnu");
    expect(libelleReference(REFERENCES, null, "fr-CA")).toBe("");
  });

  it.each([[null, 10, null], [10, null, null], [0, 0, 0], [0, 5, null], [62, 60, -3], [40, 50, 25]])(
    "calcule l'écart de %s à %s : %s %", (planifiee, produite, attendu) => {
      // Act
      const ecart = ecartPourcentage(planifiee, produite);

      // Assert
      expect(ecart).toBe(attendu);
    });

  it.each([["", "10", false], ["10", "", false], ["abc", "5", false], ["0", "0", false], ["0", "3", true], ["100", "110", false],
    ["100", "111", true], ["100", "89,5", true]])("exige un motif pour planifiée %s et produite %s : %s", (planifiee, produite, attendu) => {
    // Act
    const exige = motifExige({ planifiee, produite }, 10);

    // Assert
    expect(exige).toBe(attendu);
  });

  it.each([[-12, true], [-3, false], [null, false]])("marque ajustée une ligne d'écart %s % : %s", (ecart, attendu) => {
    // Act
    const ajustee = estAjustee({ ...LIGNE, ecartPourcentage: ecart }, 10);

    // Assert
    expect(ajustee).toBe(attendu);
  });

  it("reprend une ligne enregistrée en saisie, quantités absentes vides", () => {
    // Act
    const saisie = versSaisie(LIGNE);

    // Assert
    expect(saisie).toEqual({ recetteId: "pate", nomMets: "Pâté chinois", planifiee: "62", produite: "60", servie: "", motifEcart: "" });
    expect(versSaisie({ ...LIGNE, produite: null, servie: 58, motifEcart: "Bris" })).toMatchObject({ produite: "", servie: "58",
      motifEcart: "Bris" });
  });

  it("filtre les lignes d'un repas", () => {
    // Act
    const lignes = lignesDuRepas(JOURNEE, "souper");

    // Assert
    expect(lignes.map((ligne) => ligne.id)).toEqual(["p2"]);
  });

  it("additionne la production d'un mets au repas, ou tous repas confondus, et rend nul sans production", () => {
    // Act
    const auDiner = produiteDuMets(JOURNEE, "pate", "diner");

    // Assert
    expect(auDiner).toBe(60);
    expect(produiteDuMets(JOURNEE, "pate", "")).toBe(80);
    expect(produiteDuMets(JOURNEE, "chili", "diner")).toBeNull();
  });

  it("calcule la limite par défaut, l'heure et le montant selon la langue", () => {
    // Act
    const limite = limiteParDefaut("2026-12-03", 2);

    // Assert
    expect(limite).toBe("2026-12-05");
    expect(heureLocale("2026-12-03T13:42:00", "fr-CA")).toMatch(/13 h 42|13:42/);
    expect(montant(12.5, "fr-CA")).toContain("12,50");
  });
});
