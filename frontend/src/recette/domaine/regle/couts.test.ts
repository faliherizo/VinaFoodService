import { describe, expect, it } from "vitest";
import type { CoutRecette } from "../modele/Cout";
import { coutsParRecette, formaterMontant, ingredientsManquants } from "./couts";

const COUT: CoutRecette = { recetteId: "r", portions: 10, cout: 0.75, coutParPortion: 0.08, estPartiel: true, devise: "CAD", intervalle: null,
  lignes: [{ rang: 1, denree: "Dinde hachée", cout: null, cause: "SANS_PRIX", fournisseur: null },
    { rang: 2, denree: "Lait 2 %", cout: 0.75, cause: null, fournisseur: "Laiterie" },
    { rang: 3, denree: null, cout: null, cause: "SANS_CONVERSION", fournisseur: null }] };

describe("règles du coût au bottin (VF-88)", () => {
  it.each([["fr-CA", "CAD", "1 234,50 $"], ["en-CA", "CAD", "$1,234.50"], ["fr-CA", "EUR", "1 234,50 €"]])(
    "écrit un montant en %s dans la devise %s", (langue, devise, attendu) => {
      // Act
      const texte = formaterMontant(1234.5, devise, langue);

      // Assert
      expect(texte.replace(/\s/g, " ")).toBe(attendu);
    });

  it("nomme les ingrédients sans coût, et le rang d'une denrée inconnue", () => {
    // Act
    const manquants = ingredientsManquants(COUT, (rang) => `Ingrédient ${String(rang)}`);

    // Assert
    expect(manquants).toEqual(["Dinde hachée", "Ingrédient 3"]);
  });

  it("indexe les coûts d'une page par recette", () => {
    // Act
    const index = coutsParRecette([COUT, { ...COUT, recetteId: "q" }]);

    // Assert
    expect([...index.keys()]).toEqual(["r", "q"]);
    expect(index.get("q")?.recetteId).toBe("q");
  });
});
