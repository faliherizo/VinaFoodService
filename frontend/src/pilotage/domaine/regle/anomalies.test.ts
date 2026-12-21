import { describe, expect, it } from "vitest";
import { anomalieDoublure } from "../../../test/PilotageMemoire";
import { cheminCorrection, cheminHistorique, estOuverte, exigeMotif, filtresAnomalies, formeFacteur, semaineDuJour, versAdresseAnomalies }
  from "./anomalies";

describe("règles des anomalies", () => {
  it("lit les filtres de l'adresse et ignore les valeurs inconnues ou mal formées", () => {
    // Arrange
    const adresse = new URLSearchParams("site=s&type=METEO&etat=OUVERTE&depuis=hier&page=x");

    // Act
    const lus = filtresAnomalies((nom) => adresse.get(nom));

    // Assert
    expect(lus).toEqual({ filtres: { siteId: "s", type: "", etat: "", depuis: "" }, page: 1 });
  });

  it("lit des filtres valides et la page", () => {
    // Arrange
    const adresse = new URLSearchParams("type=SAISIE_INCOHERENTE&etat=EXCLUE&depuis=2026-11-30&page=3");

    // Act
    const lus = filtresAnomalies((nom) => adresse.get(nom));

    // Assert
    expect(lus).toEqual({ filtres: { siteId: "", type: "SAISIE_INCOHERENTE", etat: "EXCLUE", depuis: "2026-11-30" }, page: 3 });
  });

  it("n'écrit dans l'adresse que les filtres saisis et une page au-delà de la première", () => {
    // Act
    const adresse = versAdresseAnomalies({ siteId: "", type: "ECART_HORS_NORME", etat: "", depuis: "" }, 2);

    // Assert
    expect(adresse).toEqual({ type: "ECART_HORS_NORME", page: "2" });
  });

  it.each([
    ["PERTES", "/site/inventaire?site=s%2F1"],
    ["RECEPTIONS", "/approvisionnement/receptions"],
    ["PRIX_FACTURES", "/finances/prix-factures?semaine=2026-W48&ecarts=1"],
  ] as const)("mène l'écran %s à la saisie de sa donnée", (ecran, attendu) => {
    // Act
    const chemin = cheminCorrection(anomalieDoublure({ ecran, siteId: "s/1", jour: "2026-11-27" }));

    // Assert
    expect(chemin).toBe(attendu);
  });

  it.each([
    ["2026-01-01", "2026-W01"],
    ["2027-01-03", "2026-W53"],
    ["2026-12-28", "2026-W53"],
    ["2026-12-20", "2026-W51"],
    ["20261220", ""],
  ])("situe le jour %s dans la semaine ISO « %s »", (jour, attendue) => {
    // Act
    const semaine = semaineDuJour(jour);

    // Assert
    expect(semaine).toBe(attendue);
  });

  it("mène au contrôle des prix facturés sans semaine quand le jour est mal formé", () => {
    // Act
    const chemin = cheminCorrection(anomalieDoublure({ ecran: "PRIX_FACTURES", jour: "inconnu" }));

    // Assert
    expect(chemin).toBe("/finances/prix-factures");
  });

  it("mène à l'historique de la donnée, clé encodée", () => {
    // Act
    const chemin = cheminHistorique(anomalieDoublure({ cleObjet: "a|b c" }));

    // Assert
    expect(chemin).toBe("/administration/saisies?objet=a%7Cb+c");
  });

  it.each([["A_EXAMINER", true], ["PRISE_EN_CHARGE", true], ["JUSTIFIEE", false], ["EXCLUE", false]] as const)(
    "tient l'état %s pour ouvert : %s", (etat, ouverte) => {
      // Act
      const estOuverteSelonEtat = estOuverte(anomalieDoublure({ etat }));

      // Assert
      expect(estOuverteSelonEtat).toBe(ouverte);
    });

  it.each([["PRISE_EN_CHARGE", false], ["JUSTIFIEE", true], ["EXCLUE", true]] as const)("exige un motif pour %s : %s", (decision, exige) => {
    // Act
    const motifExige = exigeMotif(decision);

    // Assert
    expect(motifExige).toBe(exige);
  });

  it.each([["2026-12-04T13:05:00Z", "instant"], ["2026-12-04T13:05Z", "instant"], ["2026-12-04", "date"], ["-12.5", "nombre"],
    ["true", "booleen"], ["false", "booleen"], ["143 → 310", "texte"], [" ", "texte"]] as const)("reconnaît la forme de « %s »", (valeur, forme) => {
    // Act
    const reconnue = formeFacteur(valeur);

    // Assert
    expect(reconnue).toBe(forme);
  });
});
