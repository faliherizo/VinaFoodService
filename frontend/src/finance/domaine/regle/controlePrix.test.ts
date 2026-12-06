import { describe, expect, it } from "vitest";
import { DEMANDE_ACCEPTEE, DEMANDE_BROUILLON, DEMANDE_EMISE, LIGNE_DEMANDEE, LIGNE_EN_ECART, LIGNE_QUANTITE, LIGNE_SOUS_SEUIL,
  LIGNE_SUSPENDUE } from "../../../test/donneesControlePrix";
import { actionsDe, aUnEcartDeQuantite, decalerSemaine, estSemaineValide, lundiDe, semaineIso, signe, suiteDe } from "./controlePrix";

describe("semaines ISO 8601", () => {
  it.each([["2026-11-23", "2026-W48"], ["2026-11-29", "2026-W48"], ["2027-01-01", "2026-W53"], ["2024-12-30", "2025-W01"],
    ["2026-01-04", "2026-W01"]])("place le %s dans la semaine %s", (jour, attendue) => {
    // Act
    const semaine = semaineIso(new Date(`${jour}T12:00:00Z`));

    // Assert
    expect(semaine).toBe(attendue);
  });

  it.each([["2026-W48", true], ["2026-W53", true], ["2025-W53", false], ["2026-W00", false], ["2026-48", false], ["", false]])(
    "juge la semaine « %s » bien formée : %s", (semaine, attendu) => {
      // Act
      const valide = estSemaineValide(semaine);

      // Assert
      expect(valide).toBe(attendu);
    });

  it("trouve le lundi d'une semaine et passe d'une année à l'autre", () => {
    // Act
    const lundi = lundiDe("2026-W48");

    // Assert
    expect(lundi.toISOString().slice(0, 10)).toBe("2026-11-23");
    expect(decalerSemaine("2026-W53", 1)).toBe("2027-W01");
    expect(decalerSemaine("2026-W01", -1)).toBe("2025-W52");
  });
});

describe("suite d'une ligne contrôlée", () => {
  it("propose la demande d'une ligne en écart à qui saisit", () => {
    // Act
    const suite = suiteDe(LIGNE_EN_ECART, true);

    // Assert
    expect(suite).toEqual({ type: "demander", nature: "CREDIT" });
    expect(suiteDe(LIGNE_EN_ECART, false)).toEqual({ type: "statut", statut: "EN_ECART" });
  });

  it("montre la demande qui porte déjà la ligne, sinon son statut", () => {
    // Act
    const suite = suiteDe(LIGNE_DEMANDEE, true);

    // Assert
    expect(suite).toEqual({ type: "demande", demande: LIGNE_DEMANDEE.demande });
    expect(suiteDe(LIGNE_SOUS_SEUIL, true)).toEqual({ type: "statut", statut: "SOUS_LE_SEUIL" });
    expect(suiteDe({ ...LIGNE_EN_ECART, suite: null }, true)).toEqual({ type: "statut", statut: "EN_ECART" });
  });

  it("lit le signe d'un écart et repère un écart de quantité attesté", () => {
    // Act
    const signes = [signe(48), signe(-4.5), signe(0)];

    // Assert
    expect(signes).toEqual(["plus", "moins", "nul"]);
    expect(aUnEcartDeQuantite(LIGNE_QUANTITE)).toBe(true);
    expect(aUnEcartDeQuantite(LIGNE_EN_ECART)).toBe(false);
    expect(aUnEcartDeQuantite(LIGNE_SUSPENDUE)).toBe(false);
  });
});

describe("actions d'une demande", () => {
  it.each([
    [DEMANDE_BROUILLON, { emettre: true, repondre: false, regler: false }],
    [DEMANDE_EMISE, { emettre: false, repondre: true, regler: false }],
    [DEMANDE_ACCEPTEE, { emettre: false, repondre: false, regler: true }],
    [{ ...DEMANDE_EMISE, etat: "REFUSEE" as const }, { emettre: false, repondre: false, regler: false }],
    [{ ...DEMANDE_EMISE, etat: "REGLEE" as const }, { emettre: false, repondre: false, regler: false }],
  ])("offre selon l'état %#", (demande, attendues) => {
    // Act
    const actions = actionsDe(demande, true, true);

    // Assert
    expect(actions).toEqual(attendues);
  });

  it("n'offre rien sans les permissions", () => {
    // Act
    const actions = [actionsDe(DEMANDE_BROUILLON, true, false), actionsDe(DEMANDE_EMISE, false, true), actionsDe(DEMANDE_ACCEPTEE, false, true)];

    // Assert
    expect(actions.every((offertes) => !offertes.emettre && !offertes.repondre && !offertes.regler)).toBe(true);
  });
});
