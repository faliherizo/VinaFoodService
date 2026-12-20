import { describe, expect, it } from "vitest";
import type { Constat, Reception } from "../modele/Reception";
import {
  annoncesNonCommandees, articlesConstates, articlesRetournes, bonRecu, ecartAvis, ecartLivraison, ecartsAvis, ecartsGlobaux, estEnCours,
  estToutConstate, etapeDeReprise, etapeVoisine, etatReception, prixSaisi, propositionAvis,
} from "./receptions";
import { A_RECEVOIR, ARTICLE_LAIT, ARTICLE_POULET, AVIS_NORD, EN_COURS } from "../../../test/donneesApprovisionnement";

const CONSTAT: Constat = { quantiteLivree: 1, quantiteRetournee: 0, quantiteAcceptee: 1, motifRetourId: null, substitution: null,
  peremptionLe: null, numeroLot: null, ecart: "EXACT", saisie: { par: "chef", le: "2026-12-07T13:00:00Z" } };

function constatee(reception: Reception, ...constats: readonly Constat[]): Reception {
  return { ...reception, articles: reception.articles.map((article, rang) => ({ ...article, constat: constats[rang] ?? null })) };
}

describe("règles des réceptions", () => {
  it.each([["A_RECEVOIR", "A_RECEVOIR"], ["EN_COURS", "EN_COURS"], ["ATTESTEE", "ATTESTEE"], ["ANNULEE", "INCONNU"], [null, "INCONNU"]])(
    "lit l'état %s comme %s", (code, attendu) => {
      // Act
      const etat = etatReception(code);

      // Assert
      expect(etat).toBe(attendu);
    });

  it.each([["EXACT", "EXACT"], ["MANQUANT", "MANQUANT"], ["EN_TROP", "EN_TROP"], ["AUTRE", "INCONNU"], [undefined, "INCONNU"]])(
    "lit l'écart %s comme %s", (code, attendu) => {
      // Act
      const ecart = ecartLivraison(code);

      // Assert
      expect(ecart).toBe(attendu);
    });

  it.each([[A_RECEVOIR, false], [EN_COURS, true], [{ ...EN_COURS, etat: "ATTESTEE" as const }, false]])(
    "ne constate qu'une réception en cours (%#)", (reception, attendu) => {
      // Act
      const enCours = estEnCours(reception);

      // Assert
      expect(enCours).toBe(attendu);
    });

  it.each([
    ["le bon tant qu'elle n'est pas commencée", A_RECEVOIR, "bon"],
    ["les articles tant qu'il en reste à constater", constatee(EN_COURS, CONSTAT), "articles"],
    ["l'attestation quand tout est constaté", constatee(EN_COURS, CONSTAT, CONSTAT), "attestation"],
    ["le récapitulatif une fois attestée", { ...EN_COURS, etat: "ATTESTEE" as const }, "attestation"],
    ["le bon pour un état inconnu", { ...EN_COURS, etat: "INCONNU" as const }, "bon"],
  ])("reprend à %s", (_cas, reception, attendu) => {
    // Act
    const etape = etapeDeReprise(reception);

    // Assert
    expect(etape).toBe(attendu);
  });

  it("compte les articles constatés et exige tous les constats", () => {
    // Arrange
    const partielle = constatee(EN_COURS, CONSTAT);

    // Act
    const constates = articlesConstates(partielle);

    // Assert
    expect(constates).toBe(1);
    expect(estToutConstate(partielle)).toBe(false);
    expect(estToutConstate(constatee(EN_COURS, CONSTAT, CONSTAT))).toBe(true);
  });

  it("annonce les articles manquants et en trop, et ceux qui sont retournés", () => {
    // Arrange
    const reception = constatee(EN_COURS, { ...CONSTAT, ecart: "MANQUANT", quantiteRetournee: 0.5 }, { ...CONSTAT, ecart: "EN_TROP" });

    // Act
    const ecarts = ecartsGlobaux(reception);

    // Assert
    expect(ecarts).toEqual({ manquants: 1, enTrop: 1 });
    expect(articlesRetournes(reception).map((article) => article.denreeId)).toEqual(["d-lait"]);
    expect(ecartsGlobaux(EN_COURS)).toEqual({ manquants: 0, enTrop: 0 });
  });

  it.each([["24", 24], [" 1,5 ", 1.5], ["999999.9999", 999999.9999], ["0", null], ["-1", null], ["1.00001", null], ["1000000", null],
    ["", null], ["abc", null]])("lit le prix « %s »", (texte, attendu) => {
    // Act
    const prix = prixSaisi(texte);

    // Assert
    expect(prix).toBe(attendu);
  });

  it.each([["bon", -1, "bon"], ["bon", 1, "articles"], ["retours", -1, "articles"], ["attestation", 1, "attestation"]] as const)(
    "passe de l'étape %s (%i) à %s", (etape, decalage, attendue) => {
      // Act
      const voisine = etapeVoisine(etape, decalage);

      // Assert
      expect(voisine).toBe(attendue);
    });

  it.each([
    { cas: "sans numéro", reception: { ...EN_COURS, numeroBonLivraison: null } },
    { cas: "sans jour", reception: { ...EN_COURS, livreeLe: null } },
    { cas: "sans commencement", reception: { ...EN_COURS, commencee: null } },
  ])("ne donne aucun bon reçu $cas", ({ reception }) => {
    // Act
    const bon = bonRecu(reception);

    // Assert
    expect(bon).toBeNull();
  });

  it("donne le bon reçu d'une réception commencée", () => {
    // Act
    const bon = bonRecu(EN_COURS);

    // Assert
    expect(bon).toEqual({ numero: "BL-88412", livreeLe: "2026-12-07", par: "Alex Morin" });
  });

  it.each([["CONFORME", "CONFORME"], ["SUBSTITUTION", "SUBSTITUTION"], ["NON_COMMANDE", "NON_COMMANDE"], ["AUTRE", "INCONNU"],
    [null, "INCONNU"]])("lit le constat d'avis %s comme %s", (code, attendu) => {
    // Act
    const ecart = ecartAvis(code);

    // Assert
    expect(ecart).toBe(attendu);
  });

  it("propose la quantité, le lot et la péremption annoncés, zéro pour un manquant, rien sans avis ni ligne", () => {
    // Arrange
    const sansLigne = { ...ARTICLE_LAIT, codeProduit: "N-000" };

    // Act
    const propositions = [propositionAvis(AVIS_NORD, ARTICLE_LAIT), propositionAvis(AVIS_NORD, ARTICLE_POULET),
      propositionAvis(null, ARTICLE_LAIT), propositionAvis(AVIS_NORD, sansLigne)];

    // Assert
    expect(propositions).toEqual([
      { numeroAvis: "ASN-2026-0412", type: "QUANTITE", quantiteLivree: 0.5, lot: "L-2611", peremptionLe: "2027-01-15", codeSubstitut: null },
      { numeroAvis: "ASN-2026-0412", type: "MANQUANT", quantiteLivree: 0, lot: null, peremptionLe: null, codeSubstitut: null },
      null, null]);
  });

  it("propose le code du produit annoncé à la place d'une substitution", () => {
    // Arrange
    const avis = { ...AVIS_NORD, constats: [{ type: "SUBSTITUTION" as const, commandee: { codeProduit: "N-204", denree: "Lait 2 %",
      quantite: 1 }, annoncee: { codeProduit: "N-777", quantite: 1, lot: null, peremptionLe: null } }] };

    // Act
    const proposition = propositionAvis(avis, ARTICLE_LAIT);

    // Assert
    expect(proposition?.codeSubstitut).toBe("N-777");
  });

  it("compte les écarts de l'avis et signale les lignes non commandées", () => {
    // Act
    const resultat = [ecartsAvis(AVIS_NORD), annoncesNonCommandees(AVIS_NORD).map((constat) => constat.annoncee?.codeProduit)];

    // Assert
    expect(resultat).toEqual([3, ["N-990"]]);
  });
});
