import { describe, expect, it } from "vitest";
import { BROUILLON, ENVOYEE } from "../../../test/donneesApprovisionnement";
import type { Commande, LigneCommande } from "../modele/Commande";
import {
  canalEnvoi, estAjustee, estEmise, estModifiable, etatCommande, instantLisible, lignesAvenant, montantLigne, motifCycle, quantiteSaisie,
  sAmende, sAnnule, seConfirme, seRenvoie, statutCommande,
} from "./commandes";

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

  it.each([["CONFIRMEE", "CONFIRMEE"], ["ANNULEE", "ANNULEE"]])("lit l'état %s (VF-92)", (code, attendu) => {
    // Act
    const etat = etatCommande(code);

    // Assert
    expect(etat).toBe(attendu);
  });

  it.each([["ENVOI_EN_ECHEC", "ENVOI_EN_ECHEC"], ["RECUE_PARTIELLEMENT", "RECUE_PARTIELLEMENT"], ["PERDUE", "INCONNU"],
    [undefined, "INCONNU"]])("lit le statut %s comme %s", (code, attendu) => {
    // Act
    const statut = statutCommande(code);

    // Assert
    expect(statut).toBe(attendu);
  });

  it.each([["COURRIEL", "COURRIEL"], ["API", "API"], ["FAX", "INCONNU"], [null, "INCONNU"]])("lit le canal %s comme %s", (code, attendu) => {
    // Act
    const canal = canalEnvoi(code);

    // Assert
    expect(canal).toBe(attendu);
  });

  it.each([["ENVOYEE", true], ["CONFIRMEE", true], ["ANNULEE", false], ["A_VALIDER", false]] as const)(
    "tient le bon %s pour émis : %s", (etat, attendu) => {
      // Act
      const emise = estEmise(etat);

      // Assert
      expect(emise).toBe(attendu);
    });

  const ECHEC = [{ canal: "COURRIEL" as const, le: "2026-12-05T16:00:00Z" }];
  it.each<[string, Commande, readonly boolean[]]>([
    ["brouillon", BROUILLON, [false, false, true, false]],
    ["envoyée", ENVOYEE, [true, true, true, false]],
    ["envoyée en échec", { ...ENVOYEE, statut: "ENVOI_EN_ECHEC", echecsEnvoi: ECHEC }, [true, true, true, true]],
    ["confirmée", { ...ENVOYEE, etat: "CONFIRMEE", statut: "CONFIRMEE" }, [false, true, true, false]],
    ["reçue partiellement", { ...ENVOYEE, statut: "RECUE_PARTIELLEMENT" }, [false, false, false, false]],
    ["reçue", { ...ENVOYEE, etat: "CONFIRMEE", statut: "RECUE" }, [false, false, false, false]],
    ["au plafond d'avenants", { ...ENVOYEE, avenant: 99 }, [true, false, true, false]],
    ["annulée", { ...ENVOYEE, etat: "ANNULEE", statut: "ANNULEE", echecsEnvoi: ECHEC }, [false, false, false, false]],
    ["d'état inconnu", { ...ENVOYEE, etat: "INCONNU", statut: "INCONNU" }, [false, false, false, false]],
  ])("propose les actions du cycle sur une commande %s (VF-92)", (_cas, commande, attendu) => {
    // Act
    const actions = [seConfirme(commande), sAmende(commande), sAnnule(commande), seRenvoie(commande)];

    // Assert
    expect(actions).toEqual(attendu);
  });

  it.each([["  Camp fermé  ", "Camp fermé"], ["   ", null], ["x".repeat(500), "x".repeat(500)], ["x".repeat(501), null]])(
    "lit le motif « %s »", (texte, attendu) => {
      // Act
      const motif = motifCycle(texte);

      // Assert
      expect(motif).toBe(attendu);
    });

  it("ne garde dans l'avenant que les quantités changées", () => {
    // Act
    const lignes = lignesAvenant([LIGNE, { ...LIGNE, denreeId: "e" }, { ...LIGNE, denreeId: "f" }], { d: "2,5", e: "1" });

    // Assert
    expect(lignes).toEqual([{ denreeId: "d", quantite: 2.5 }]);
  });

  it("refuse un avenant dont une quantité est invalide", () => {
    // Act
    const lignes = lignesAvenant([LIGNE], { d: "-1" });

    // Assert
    expect(lignes).toBeNull();
  });

  it.each([["2026-12-05T16:00:00Z", /2026/], ["pas une date", /^pas une date$/]])("rend l'instant %s lisible", (iso, attendu) => {
    // Act
    const texte = instantLisible(iso, "fr-CA");

    // Assert
    expect(texte).toMatch(attendu);
  });
});
