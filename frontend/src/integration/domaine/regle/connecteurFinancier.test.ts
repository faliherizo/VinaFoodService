import { describe, expect, it } from "vitest";
import type { ConnecteurFinancier } from "../modele/ConnecteurFinancier";
import {
  basculerCapaciteComptable, chargementsOfferts, etatConnecteurFinancier, REGLAGE_INITIAL, texteOuNul,
} from "./connecteurFinancier";

const MAINTENANT = new Date("2026-12-06T12:00:00Z");
const CONNECTEUR: ConnecteurFinancier = {
  reglage: REGLAGE_INITIAL,
  sante: { dernierSucces: null, dernierEchec: null, dernierCode: null, echecsConsecutifs: 0, ouvertJusqua: null },
  prochains: { budgets: null, factures: null, paiements: null },
  fraicheur: { dernierChargement: null, dernierEchec: null, enRetard: false },
  version: 1,
};

function avec(sante: Partial<ConnecteurFinancier["sante"]>, actif = true): ConnecteurFinancier {
  return { ...CONNECTEUR, reglage: { ...REGLAGE_INITIAL, actif }, sante: { ...CONNECTEUR.sante, ...sante } };
}

describe("règles du connecteur financier", () => {
  it("dit l'état : inactif, suspendu, en erreur, en service, jamais servi", () => {
    // Arrange
    const connecteurs = [
      avec({ ouvertJusqua: "2026-12-06T13:00:00Z" }, false),
      avec({ ouvertJusqua: "2026-12-06T13:00:00Z", dernierEchec: "2026-12-06T11:00:00Z" }),
      avec({ ouvertJusqua: "2026-12-06T11:00:00Z", dernierEchec: "2026-12-06T11:00:00Z" }),
      avec({ dernierSucces: "2026-12-06T10:00:00Z", dernierEchec: "2026-12-06T11:00:00Z" }),
      avec({ dernierSucces: "2026-12-06T11:00:00Z", dernierEchec: "2026-12-06T10:00:00Z" }),
      avec({}),
    ];

    // Act
    const etats = connecteurs.map((connecteur) => etatConnecteurFinancier(connecteur, MAINTENANT));

    // Assert
    expect(etats).toEqual(["INACTIF", "SUSPENDU", "EN_ERREUR", "EN_ERREUR", "EN_SERVICE", "JAMAIS"]);
  });

  it("ramène une saisie vide à null et rogne les autres", () => {
    // Act
    const valeurs = [texteOuNul("  "), texteOuNul(" sap-btp-client ")];

    // Assert
    expect(valeurs).toEqual([null, "sap-btp-client"]);
  });

  it("ajoute ou retire un échange en gardant l'ordre canonique", () => {
    // Act
    const capacites = [basculerCapaciteComptable(["DEMANDES"], "BUDGETS"), basculerCapaciteComptable(["BUDGETS", "DEMANDES"], "BUDGETS")];

    // Assert
    expect(capacites).toEqual([["BUDGETS", "DEMANDES"], ["DEMANDES"]]);
  });

  it("n'offre à la demande que les chargements des échanges entrants assurés", () => {
    // Act
    const offerts = chargementsOfferts({ ...REGLAGE_INITIAL, capacites: ["PAIEMENTS", "ENGAGEMENTS", "BUDGETS"] });

    // Assert
    expect(offerts).toEqual(["BUDGETS", "PAIEMENTS"]);
  });
});
