import { describe, expect, it } from "vitest";
import type { LigneCommande } from "../modele/Commande";
import { estAjustee, estModifiable, etatCommande, montantLigne, quantiteSaisie } from "./commandes";

const LIGNE: LigneCommande = { denreeId: "d", denree: "Poulet", uniteId: "kg", codeProduit: "N-1", format: "Caisse de 18 kg", facteur: 18,
  besoinMenus: 9, stock: 0, enAttente: 0, net: 9, proposee: 1, quantite: 1, prix: 89.5, montant: 89.5 };

describe("règles des commandes", () => {
  it.each([["BROUILLON", "BROUILLON"], ["A_VALIDER", "A_VALIDER"], ["ENVOYEE", "ENVOYEE"], ["RECUE", "INCONNU"], [null, "INCONNU"]])(
    "lit l'état %s comme %s", (code, attendu) => {
      // Act
      const etat = etatCommande(code);

      // Assert
      expect(etat).toBe(attendu);
    });

  it.each([["BROUILLON", true], ["A_VALIDER", false], ["ENVOYEE", false], ["INCONNU", false]] as const)(
    "ne modifie que le brouillon (%s)", (etat, attendu) => {
      // Act
      const modifiable = estModifiable(etat);

      // Assert
      expect(modifiable).toBe(attendu);
    });

  it.each([["3", 3], [" 2,5 ", 2.5], ["0", 0], ["99999.999", 99999.999], ["-1", null], ["1.0001", null], ["100000", null], ["", null],
    ["abc", null]])("lit la quantité « %s »", (texte, attendu) => {
    // Act
    const quantite = quantiteSaisie(texte);

    // Assert
    expect(quantite).toBe(attendu);
  });

  it("calcule le montant d'une ligne au cent", () => {
    // Act
    const montant = montantLigne(LIGNE, 3);

    // Assert
    expect(montant).toBe(268.5);
  });

  it("signale une quantité ajustée", () => {
    // Act
    const ajustee = estAjustee({ ...LIGNE, quantite: 2 });

    // Assert
    expect(ajustee).toBe(true);
    expect(estAjustee(LIGNE)).toBe(false);
  });
});
