import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { ApprovisionnementGatewayHttp } from "./ApprovisionnementGatewayHttp";

const RESUME = { id: "c", numero: "C-2026-0001", siteId: "s", site: "Camp Nord", fournisseurId: "f", fournisseur: "Distribution Nord",
  livraisonLe: "2026-12-07", etat: "ENVOYEE", montant: 110.9, lignes: 2 };
const ACTE = { par: "chef", le: "2026-12-07T13:00:00Z" };
const ARTICLE = { denreeId: "d", denree: "Poulet", uniteId: "kg", codeProduit: "N-1", format: "caisses de 18 kg", facteur: 18, commandee: 1,
  prix: 89.5 };
const CONSTAT = { quantiteLivree: 1, quantiteRetournee: 0.5, quantiteAcceptee: 0.5, motifRetourId: "m", substitution: { description: "Lait 1 %",
  prix: null, estAcceptee: true }, peremptionLe: "2026-12-20", numeroLot: "L-2611", ecart: "EXACT", saisie: ACTE };

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/approvisionnement/receptions?page=1&taille=20": () => ({ elements: [{ commande: RESUME, etatReception: "EN_COURS" }],
      page: 1, totalPages: 1 }),
    "/api/v1/approvisionnement/receptions?siteId=s&fournisseurId=f&page=2&taille=20": () => ({
      elements: [{ commande: RESUME, etatReception: "PERDUE" }], page: 2, totalPages: 2 }),
    "/api/v1/approvisionnement/receptions/references": () => ({ motifsRetour: [{ id: "m", code: "QUALITE", libelles: null,
      estEnVigueur: true }] }),
    "/api/v1/approvisionnement/commandes/c/reception": () => ({ commande: RESUME, etat: "ATTESTEE", version: 3, numeroBonLivraison: "BL-1",
      livreeLe: "2026-12-07", commencee: ACTE, attestee: ACTE, montantRetours: 44.75,
      articles: [{ ...ARTICLE, constat: CONSTAT }, { ...ARTICLE, denreeId: "e", denree: null, format: null,
        constat: { ...CONSTAT, motifRetourId: null, substitution: { description: "Crème", prix: 3, estAcceptee: false }, peremptionLe: null,
          ecart: "AUTRE" } }],
      remboursement: { numero: "R-2026-0001", montant: 44.75, emiseLe: "2026-12-07T14:00:00Z",
        retours: [{ denreeId: "d", denree: null, motifRetourId: "m", quantite: 0.5, prix: 89.5, montant: 44.75 }] } }),
    "/api/v1/approvisionnement/commandes/v/reception": () => ({ commande: RESUME, etat: "A_RECEVOIR", version: 0, montantRetours: 0,
      remboursement: { numero: "R-2026-0002", montant: 0, emiseLe: "2026-12-07T14:00:00Z" } }),
    "/api/v1/approvisionnement/commandes/w/reception": () => ({ commande: RESUME, etat: "EN_COURS", version: 1, numeroBonLivraison: null,
      livreeLe: null, commencee: ACTE, attestee: null, montantRetours: 0, remboursement: null,
      articles: [{ ...ARTICLE }, { ...ARTICLE, denreeId: "e", constat: { quantiteLivree: 1, quantiteRetournee: 0, quantiteAcceptee: 1,
        ecart: "MANQUANT", saisie: ACTE, substitution: { description: "Lait 1 %", estAcceptee: true } } },
      { ...ARTICLE, denreeId: "g", constat: { quantiteLivree: 0, quantiteRetournee: 0, quantiteAcceptee: 0, ecart: "MANQUANT",
        saisie: ACTE } }] }),
    "/api/v1/approvisionnement/commandes/a/reception": () => ({ commande: RESUME, etat: "EN_COURS", version: 1, montantRetours: 0,
      avisLivraison: { id: "av", numero: "ASN-1", recuLe: "2026-12-06T21:00:00Z", livraisonPrevue: "2026-12-07", conforme: false,
        ecarts: [{ type: "QUANTITE", commandee: { codeProduit: "N-1", denree: "Poulet", format: "Caisse", quantite: 1 },
          annoncee: { codeProduit: "N-1", quantite: 0.5, lot: "L-1", peremption: "2027-01-15" }, difference: -0.5 },
        { type: "MANQUANT", commandee: { codeProduit: "N-2", denree: null, quantite: 1 }, annoncee: null },
        { type: "NON_COMMANDE", annoncee: { codeProduit: "N-9", quantite: 2 } }, { type: "INATTENDU" }] } }),
    "/api/v1/approvisionnement/commandes/b/reception": () => ({ commande: RESUME, etat: "EN_COURS", version: 1, montantRetours: 0,
      avisLivraison: { id: "av", numero: "ASN-2", recuLe: "2026-12-06T21:00:00Z", conforme: true } }),
    "/api/v1/approvisionnement/commandes/c%2F1/reception": () => ({ id: "r" }),
    "PUT /api/v1/approvisionnement/commandes/c/reception/lignes/d%2F1": () => undefined,
    "/api/v1/approvisionnement/commandes/c/reception/attestation": () => undefined,
  });
  return { http, approvisionnement: new ApprovisionnementGatewayHttp(http) };
}

describe("ApprovisionnementGatewayHttp — réceptions (VF-10)", () => {
  it("lit une page de réceptions, filtrée ou non, et tolère un état inconnu", async () => {
    // Arrange
    const { approvisionnement } = gateway();

    // Act
    const [toutes, filtrees] = await Promise.all([approvisionnement.listerReceptions({ siteId: "", fournisseurId: "" }, 1),
      approvisionnement.listerReceptions({ siteId: "s", fournisseurId: "f" }, 2)]);

    // Assert
    expect(toutes).toEqual({ elements: [{ commande: RESUME, etat: "EN_COURS" }], page: 1, totalPages: 1 });
    expect(filtrees.elements[0]?.etat).toBe("INCONNU");
  });

  it("lit les motifs de retour, absents valant une liste vide", async () => {
    // Arrange
    const { approvisionnement } = gateway();
    const sansMotif = new ApprovisionnementGatewayHttp(new ClientHttpFactice({ "/api/v1/approvisionnement/receptions/references": () => ({}) }));

    // Act
    const [motifs, aucun] = await Promise.all([approvisionnement.listerMotifsRetour(), sansMotif.listerMotifsRetour()]);

    // Assert
    expect(motifs).toEqual([{ id: "m", code: "QUALITE", libelles: {}, estEnVigueur: true }]);
    expect(aucun).toEqual([]);
  });

  it("lit une réception attestée avec ses constats et sa demande de remboursement", async () => {
    // Arrange
    const { approvisionnement } = gateway();

    // Act
    const reception = await approvisionnement.lireReception("c");

    // Assert
    expect(reception).toMatchObject({ etat: "ATTESTEE", version: 3, numeroBonLivraison: "BL-1", livreeLe: "2026-12-07", commencee: ACTE,
      attestee: ACTE, montantRetours: 44.75 });
    expect(reception.articles[0]).toEqual({ ...ARTICLE, constat: CONSTAT });
    expect(reception.articles[1]).toMatchObject({ denree: "", format: "", constat: { motifRetourId: null, peremptionLe: null,
      ecart: "INCONNU", substitution: { description: "Crème", prix: 3, estAcceptee: false } } });
    expect(reception.remboursement?.retours).toEqual([{ denreeId: "d", denree: "", motifRetourId: "m", quantite: 0.5, prix: 89.5,
      montant: 44.75 }]);
  });

  it("lit une réception à recevoir sans bon, articles ni retours", async () => {
    // Arrange
    const { approvisionnement } = gateway();

    // Act
    const reception = await approvisionnement.lireReception("v");

    // Assert
    expect(reception).toMatchObject({ etat: "A_RECEVOIR", numeroBonLivraison: null, livreeLe: null, commencee: null, attestee: null,
      articles: [], remboursement: { retours: [] } });
  });

  it("lit une réception en cours dont les champs facultatifs sont absents", async () => {
    // Arrange
    const { approvisionnement } = gateway();

    // Act
    const reception = await approvisionnement.lireReception("w");

    // Assert
    expect(reception).toMatchObject({ etat: "EN_COURS", numeroBonLivraison: null, livreeLe: null, attestee: null, remboursement: null });
    expect(reception.articles.map((article) => article.constat)).toEqual([null,
      { quantiteLivree: 1, quantiteRetournee: 0, quantiteAcceptee: 1, motifRetourId: null, peremptionLe: null, numeroLot: null,
        ecart: "MANQUANT", saisie: ACTE, substitution: { description: "Lait 1 %", prix: null, estAcceptee: true } },
      { quantiteLivree: 0, quantiteRetournee: 0, quantiteAcceptee: 0, motifRetourId: null, peremptionLe: null, numeroLot: null,
        ecart: "MANQUANT", saisie: ACTE, substitution: null }]);
  });

  it("lit l'avis de livraison proposé : constats, lot, péremption ; champs absents et type inconnu tolérés", async () => {
    // Arrange
    const { approvisionnement } = gateway();

    // Act
    const [avec, sansDetail, sans] = await Promise.all([approvisionnement.lireReception("a"), approvisionnement.lireReception("b"),
      approvisionnement.lireReception("w")]);

    // Assert
    expect(avec.avis).toEqual({ numero: "ASN-1", recuLe: "2026-12-06T21:00:00Z", livraisonPrevue: "2026-12-07", estConforme: false,
      constats: [
        { type: "QUANTITE", commandee: { codeProduit: "N-1", denree: "Poulet", quantite: 1 },
          annoncee: { codeProduit: "N-1", quantite: 0.5, lot: "L-1", peremptionLe: "2027-01-15" } },
        { type: "MANQUANT", commandee: { codeProduit: "N-2", denree: "", quantite: 1 }, annoncee: null },
        { type: "NON_COMMANDE", commandee: null, annoncee: { codeProduit: "N-9", quantite: 2, lot: null, peremptionLe: null } },
        { type: "INCONNU", commandee: null, annoncee: null }] });
    expect(sansDetail.avis).toEqual({ numero: "ASN-2", recuLe: "2026-12-06T21:00:00Z", livraisonPrevue: null, estConforme: true,
      constats: [] });
    expect(sans.avis).toBeNull();
  });

  it("commence la réception et envoie les champs vides comme absents", async () => {
    // Arrange
    const { http, approvisionnement } = gateway();

    // Act
    await approvisionnement.commencerReception("c/1", { numeroBonLivraison: " BL-88412 ", livreeLe: "" });

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/approvisionnement/commandes/c%2F1/reception",
      corps: { numeroBonLivraison: "BL-88412", livreeLe: null } }]);
  });

  it.each([
    { cas: "conforme, sans substitution", saisie: { quantiteLivree: 1, estConforme: true, motifRetourId: "m", quantiteRetournee: 1,
      substitution: null, peremptionLe: "", numeroLot: " " }, corps: { quantiteLivree: 1, estConforme: true, motifRetourId: null,
      quantiteRetournee: null, substitution: null, peremptionLe: null, numeroLot: null } },
    { cas: "non conforme, substituée", saisie: { quantiteLivree: 2, estConforme: false, motifRetourId: "", quantiteRetournee: 2,
      substitution: { description: " ", prix: 24, estAcceptee: false }, peremptionLe: "2026-12-20", numeroLot: " L-2611 " },
    corps: { quantiteLivree: 2, estConforme: false, motifRetourId: null, quantiteRetournee: 2,
      substitution: { description: null, prix: 24, estAcceptee: false }, peremptionLe: "2026-12-20", numeroLot: "L-2611" } },
  ])("constate un article $cas sur la version lue", async ({ saisie, corps }) => {
    // Arrange
    const { http, approvisionnement } = gateway();

    // Act
    await approvisionnement.constaterArticle("c", "d/1", saisie, 4);

    // Assert
    expect(http.appels).toEqual([{ chemin: "PUT /api/v1/approvisionnement/commandes/c/reception/lignes/d%2F1", corps, version: 4 }]);
  });

  it("atteste la réception sur la version lue", async () => {
    // Arrange
    const { http, approvisionnement } = gateway();

    // Act
    await approvisionnement.attesterReception("c", 5);

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/approvisionnement/commandes/c/reception/attestation", corps: { atteste: true },
      version: 5 }]);
  });
});
