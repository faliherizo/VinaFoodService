import { describe, expect, it } from "vitest";
import type { ReferencesBudgetsDto } from "../dto/BudgetsDto";
import { versCorpsTauxChange, versReferencesBudgets } from "./mappeurBudgets";

const REFERENCES: ReferencesBudgetsDto = { exerciceCourant: 2026, aujourdhui: "2026-12-06", semaineCourante: "2026-W49", porteeLimitee: false,
  sites: [], prestataires: [], frequences: ["MENSUELLE"], parametres: { seuilAvertissement: 5, seuilCritique: 10, version: 0 },
  derniereEcriture: "2026-12-02", donneesComptables: { connecteurActif: true, dernierEchec: "2026-11-26T05:00:00Z", enRetard: true } };

describe("mappeur des budgets", () => {
  it("ramène à null un dernier chargement absent et garde l'échec reçu", () => {
    // Act
    const references = versReferencesBudgets(REFERENCES);

    // Assert
    expect(references.donneesComptables).toEqual({ connecteurActif: true, dernierChargement: null, dernierEchec: "2026-11-26T05:00:00Z",
      enRetard: true });
  });

  it("normalise la devise d'un taux et envoie nulle une date absente, pour que le serveur nomme le champ", () => {
    // Act
    const corps = [{ devise: " usd ", dateEffet: "2026-12-06", taux: "1.3725" }, { devise: "EUR", dateEffet: "", taux: "1.5" }].map(versCorpsTauxChange);

    // Assert
    expect(corps).toEqual([{ devise: "USD", dateEffet: "2026-12-06", taux: 1.3725 }, { devise: "EUR", dateEffet: null, taux: 1.5 }]);
  });
});
