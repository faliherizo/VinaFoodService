import { describe, expect, it } from "vitest";
import type { Constat, Reception } from "../modele/Reception";
import {
  annoncesNonCommandees, articlesConstates, articlesRetournes, bonRecu, ecartAvis, ecartLivraison, ecartsAvis, ecartsGlobaux, estEnCours,
  estToutConstate, etapeDeReprise, etapeVoisine, etatReception, prixSaisi, propositionAvis,
  articlesRestants, attendUnBon, ecartPrixSubstitut, estRechercheSubstitut, estReliquatAttendu, etatAffiche, motifSolde, nomDuLieu,
  peutJoindrePhoto, refusPhoto, reliquatReception, substitutDuProduit, typePhoto,
} from "./receptions";
import { A_RECEVOIR, ARTICLE_LAIT, ARTICLE_POULET, AVIS_NORD, EN_COURS } from "../../../test/donneesApprovisionnement";

const CONSTAT: Constat = { quantiteLivree: 1, quantiteRetournee: 0, quantiteAcceptee: 1, motifRetourId: null, substitution: null,
  peremptionLe: null, numeroLot: null, lieuStockageId: null, ecart: "EXACT", saisie: { par: "chef", le: "2026-12-07T13:00:00Z" } };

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

describe("règles des réceptions — reliquat, photos, substituts et lieux (VF-91)", () => {
  const ATTESTEE: Reception = { ...EN_COURS, etat: "ATTESTEE", attestee: { par: "chef", le: "2026-12-07T15:00:00Z" } };
  const RETOURNE: Constat = { ...CONSTAT, quantiteRetournee: 1, quantiteAcceptee: 0, motifRetourId: "m" };
  const PHOTO = { id: "ph-1", typeMedia: "image/jpeg", taille: 10, deposeeLe: "2026-12-07T13:30:00Z" };
  const SUBSTITUT = { articleId: "a-9", denreeId: "d-cuisse", denree: "Cuisses de poulet", uniteId: "u-kg", codeProduit: "N-9",
    format: "caisses de 10 kg", facteur: 10, prix: 60.004 };

  it("lit le reliquat et tolère un code inconnu", () => {
    // Act
    const reliquats = ["AUCUN", "ATTENDU", "SOLDE", "AUTRE", null, undefined].map(reliquatReception);

    // Assert
    expect(reliquats).toEqual(["AUCUN", "ATTENDU", "SOLDE", "INCONNU", "INCONNU", "INCONNU"]);
  });

  it.each([
    { cas: "à recevoir", reception: A_RECEVOIR, attendu: false, bon: true, etat: "A_RECEVOIR" },
    { cas: "en cours", reception: EN_COURS, attendu: false, bon: false, etat: "EN_COURS" },
    { cas: "attestée sans reliquat", reception: ATTESTEE, attendu: false, bon: false, etat: "ATTESTEE" },
    { cas: "attestée, reliquat attendu", reception: { ...ATTESTEE, reliquat: "ATTENDU" as const }, attendu: true, bon: true,
      etat: "RELIQUAT_ATTENDU" },
    { cas: "attestée, reliquat soldé", reception: { ...ATTESTEE, reliquat: "SOLDE" as const }, attendu: false, bon: false,
      etat: "RELIQUAT_SOLDE" },
  ])("$cas : reliquat attendu, bon attendu et état annoncé", ({ reception, attendu, bon, etat }) => {
    // Act
    const resultat = [estReliquatAttendu(reception), attendUnBon(reception), etatAffiche(reception)];

    // Assert
    expect(resultat).toEqual([attendu, bon, etat]);
  });

  it("retient les seuls articles dont une quantité reste à livrer", () => {
    // Arrange
    const reception = { ...EN_COURS, articles: [{ ...ARTICLE_LAIT, restante: 0.5 }, { ...ARTICLE_POULET, restante: 0 }] };

    // Act
    const restants = articlesRestants(reception).map((article) => article.denreeId);

    // Assert
    expect(restants).toEqual(["d-lait"]);
  });

  it.each([
    { cas: "un retour d'une réception en cours", reception: EN_COURS, constat: RETOURNE, photos: 2, permis: true },
    { cas: "un constat sans retour", reception: EN_COURS, constat: CONSTAT, photos: 0, permis: false },
    { cas: "un article non constaté", reception: EN_COURS, constat: null, photos: 0, permis: false },
    { cas: "le plafond atteint", reception: EN_COURS, constat: RETOURNE, photos: 3, permis: false },
    { cas: "une réception attestée", reception: ATTESTEE, constat: RETOURNE, photos: 0, permis: false },
  ])("permet de joindre une photo selon $cas", ({ reception, constat, photos, permis }) => {
    // Arrange
    const article = { ...ARTICLE_LAIT, constat, photos: Array.from({ length: photos }, (_, rang) => ({ ...PHOTO, id: `ph-${String(rang)}` })) };

    // Act
    const resultat = peutJoindrePhoto(reception, article);

    // Assert
    expect(resultat).toBe(permis);
  });

  it.each([
    { cas: "absente", fichier: null, refus: "approvisionnement.reception.photo-requise" },
    { cas: "trop lourde", fichier: new Blob([new Uint8Array(5 * 1024 * 1024 + 1)]), refus: "approvisionnement.reception.photo-taille-invalide" },
    { cas: "au plafond de taille", fichier: new Blob([new Uint8Array(5 * 1024 * 1024)]), refus: undefined },
  ])("refuse localement une photo $cas", ({ fichier, refus }) => {
    // Act
    const resultat = refusPhoto(fichier);

    // Assert
    expect(resultat).toBe(refus);
  });

  it("envoie une photo PNG sous son type, toute autre sous JPEG", () => {
    // Act
    const types = [new Blob([""], { type: "image/png" }), new Blob([""], { type: "image/jpeg" }), new Blob([""])].map(typePhoto);

    // Assert
    expect(types).toEqual(["image/png", "image/jpeg", "image/jpeg"]);
  });

  it("recherche un substitut à partir de 2 caractères significatifs", () => {
    // Act
    const resultat = ["c", " c ", "cu", " cu "].map(estRechercheSubstitut);

    // Assert
    expect(resultat).toEqual([false, false, true, true]);
  });

  it("garde un motif de solde de 1 à 500 caractères, rogné", () => {
    // Act
    const motifs = ["  Rupture  ", " ", "a".repeat(500), "a".repeat(501)].map(motifSolde);

    // Assert
    expect(motifs).toEqual(["Rupture", null, "a".repeat(500), null]);
  });

  it("reprend le substitut figé au dernier constat, aucun sans produit", () => {
    // Arrange
    const produit = { denreeId: "d-cuisse", denree: "Cuisses de poulet", articleId: "a-9", codeProduit: "N-9", format: "caisses de 10 kg",
      facteur: 10, uniteId: "u-kg", prixConvenu: 60 };

    // Act
    const resultat = [substitutDuProduit(produit), substitutDuProduit(null)];

    // Assert
    expect(resultat).toEqual([{ articleId: "a-9", denreeId: "d-cuisse", denree: "Cuisses de poulet", uniteId: "u-kg", codeProduit: "N-9",
      format: "caisses de 10 kg", facteur: 10, prix: 60 }, null]);
  });

  it("calcule l'écart de prix du substitut au prix convenu de l'article commandé, au cent", () => {
    // Act
    const ecart = ecartPrixSubstitut(ARTICLE_POULET, SUBSTITUT);

    // Assert
    expect(ecart).toBe(-29.5);
  });

  it("nomme le lieu choisi, par son code s'il n'a pas de nom, rien s'il n'est pas lu", () => {
    // Arrange
    const lieux = [{ id: "l-1", code: "CF-1", nom: "Chambre froide" }, { id: "l-2", code: "SEC", nom: "" }];

    // Act
    const noms = ["l-1", "l-2", "l-3"].map((id) => nomDuLieu(lieux, id));

    // Assert
    expect(noms).toEqual(["Chambre froide", "SEC", null]);
  });
});
