import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { ControlePrixGatewayHttp } from "./ControlePrixGatewayHttp";

const BASE = "/api/v1/finance";
const LIGNE = { factureId: "f1", factureNumero: "F-1", fournisseurId: "b", fournisseurNom: "Boréal", siteId: "s", siteNom: "Camp",
  dateFacture: "2026-11-24", commandeNumero: "C-2026-0003", devise: "CAD", receptionAttestee: true, livreeLe: "2026-11-24", denreeId: "d",
  designation: "Saumon", quantiteFacturee: 40, prixFacture: 21, quantiteRecue: 40, prixConvenu: 19.8, sourcePrix: "CONTRAT",
  tolerancePourcentage: 1, toleranceMontant: 5, ecartPrix: 48, ecartQuantite: 0, ecart: 48, statut: "EN_ECART", suite: "CREDIT",
  demande: { id: "d1", numero: "CR-2026-0001", nature: "CREDIT", etat: "EMISE" } };
const DEMANDE = { id: "d/1", numero: "CR-2026-0001", nature: "CREDIT", etat: "EMISE", fournisseurId: "b", fournisseurNom: "Boréal", siteId: "s",
  factureId: "f1", factureNumero: "F-1", montant: 48, devise: "CAD", preparee: { par: "c", le: "2026-11-26T14:00:00Z" }, version: 1 };
const TOLERANCES = { tolerancePourcentage: 1, toleranceMontant: 5, seuilDoubleControle: null, version: 1 };
const PARAMETRES = { ...TOLERANCES, reponseDemandes: "FOURNISSEUR" };

function gateway() {
  const http = new ClientHttpFactice({
    [`${BASE}/controle-prix/references`]: () => ({ perimetre: "FOURNISSEUR", fournisseurs: [{ id: "b", nom: "Boréal" }], sites: [],
      semaineCourante: "2026-W49", parametres: { ...TOLERANCES, devise: "CAD" } }),
    [`${BASE}/controle-prix?semaine=2026-W48&fournisseurId=b&ecartsSeulement=true&page=2&taille=20`]: () => ({ semaine: "2026-W48",
      du: "2026-11-23", au: "2026-11-29", indicateurs: { facturesControlees: 1, lignesEnEcart: 1, montantEnEcart: 48 },
      lignes: { elements: [LIGNE, { ...LIGNE, denreeId: "e", demande: null, sourcePrix: null }], page: 2, taille: 20, total: 22, totalPages: 2 } }),
    [`${BASE}/controle-prix/commandes/C-2026-0003`]: () => ({ commandeId: "c", numero: "C-2026-0003", fournisseurId: "b", fournisseurNom: "Boréal",
      siteId: "s", siteNom: "Camp", receptionAttestee: false, livreeLe: null, articles: [{ denreeId: "d", designation: "Saumon", codeProduit: "S",
        format: "kg", quantiteCommandee: 3, quantiteRecue: null, prixCommande: 20 }] }),
    [`${BASE}/factures`]: () => ({ id: "f9" }),
    [`${BASE}/demandes?etat=EMISE&page=1&taille=20`]: () => ({ elements: [DEMANDE], page: 1, taille: 20, total: 1, totalPages: 1 }),
    [`${BASE}/demandes?page=1&taille=20`]: () => ({ elements: [], page: 1, taille: 20, total: 0, totalPages: 0 }),
    [`${BASE}/demandes/d%2F1`]: () => ({ demande: DEMANDE, motif: "Prix", lignes: [{ denreeId: "d", designation: "Saumon", montant: 48,
      facteurs: { prixConvenu: 19.8, prixFacture: 21, quantiteFacturee: 40, quantiteRecue: 40, sourcePrix: "CONTRAT", ecartPrix: 48, ecartQuantite: 0 } }],
    actes: { preparation: { par: "c", le: "2026-11-26T14:00:00Z" }, emission: null, reponse: null, reglement: null } }),
    [`${BASE}/demandes/d3`]: () => ({ demande: { ...DEMANDE, id: "d3", etat: "REFUSEE" }, motif: "Prix", lignes: [],
      actes: { preparation: { par: "c", le: "2026-11-26T14:00:00Z" }, emission: null, reponse: { par: "f", le: "2026-11-27T10:00:00Z",
        acceptee: false, motifRefus: "Non", canal: "PORTAIL_FOURNISSEUR", montantAccepte: null }, reglement: null } }),
    [`${BASE}/demandes`]: () => ({ id: "d2", numero: "CH-2026-0001", nature: "CHARGE", montant: 30 }),
    [`${BASE}/demandes/d2/emission`]: () => undefined,
    [`${BASE}/demandes/d2/reponse`]: () => undefined,
    [`${BASE}/demandes/d2/reglement`]: () => undefined,
    [`${BASE}/controle-prix/parametres`]: () => PARAMETRES,
    [`PUT ${BASE}/controle-prix/parametres`]: () => undefined,
    [`${BASE}/controle-prix/export.csv?semaine=2026-W48&ecartsSeulement=false`]: () => "Facture;Date",
    [`${BASE}/demandes/d%2F1/pieces-jointes`]: () => [{ id: "p1", nom: "bon.pdf", typeMedia: "application/pdf", taille: 12, empreinte: "a",
      deposeePar: "c", deposeeLe: "2026-12-15T14:00:00Z" }],
    [`DEPOT ${BASE}/demandes/d%2F1/pieces-jointes?nom=bon+de+livraison.pdf`]: () => ({ id: "p2" }),
    [`DEPOT ${BASE}/demandes/d%2F1/pieces-jointes?nom=sans-type`]: () => ({ id: "p3" }),
    [`${BASE}/demandes/d%2F1/pieces-jointes/p%2F1`]: () => "%PDF-",
  });
  return { http, controle: new ControlePrixGatewayHttp(http) };
}

describe("ControlePrixGatewayHttp", () => {
  it("lit les références et une page du contrôle filtré", async () => {
    // Arrange
    const { controle } = gateway();

    // Act
    const references = await controle.lireReferences();

    // Assert
    expect(references.perimetre).toBe("FOURNISSEUR");
    expect(references.parametres.devise).toBe("CAD");
    const page = await controle.lireControle({ semaine: "2026-W48", fournisseurId: "b", ecartsSeulement: true }, 2);
    expect(page.indicateurs.montantEnEcart).toBe(48);
    expect(page.lignes).toMatchObject({ page: 2, totalPages: 2, total: 22 });
    expect(page.lignes.elements[0]?.demande).toEqual(LIGNE.demande);
    expect(page.lignes.elements[1]?.demande).toBeNull();
  });

  it("lit la commande à facturer et envoie la facture saisie, nombres convertis", async () => {
    // Arrange
    const { http, controle } = gateway();

    // Act
    const cree = await controle.saisirFacture({ numero: " F-9 ", dateFacture: "2026-11-24", commandeNumero: "C-2026-0003", devise: "",
      lignes: [{ denreeId: "d", quantiteFacturee: "2,5", prixFacture: "" }] });

    // Assert
    expect(cree).toEqual({ id: "f9" });
    expect(http.appels.at(-1)?.corps).toEqual({ numero: "F-9", dateFacture: "2026-11-24", commandeNumero: "C-2026-0003", devise: null,
      lignes: [{ denreeId: "d", quantiteFacturee: 2.5, prixFacture: null }] });
    expect((await controle.lireCommande(" C-2026-0003 ")).articles[0]?.prixCommande).toBe(20);
  });

  it("liste et lit les demandes", async () => {
    // Arrange
    const { controle } = gateway();

    // Act
    const page = await controle.listerDemandes("EMISE", 1);

    // Assert
    expect(page.elements[0]?.numero).toBe("CR-2026-0001");
    expect((await controle.listerDemandes("", 1)).total).toBe(0);
    const detail = await controle.lireDemande("d/1");
    expect(detail.lignes[0]?.facteurs.sourcePrix).toBe("CONTRAT");
    expect(detail.actes.emission).toBeNull();
    expect((await controle.lireDemande("d3")).actes.reponse?.canal).toBe("PORTAIL_FOURNISSEUR");
  });

  it("prépare une demande et envoie ses transitions sur la version lue", async () => {
    // Arrange
    const { http, controle } = gateway();

    // Act
    const cree = await controle.preparerDemande({ factureId: "f1", denreeIds: ["d"], motif: "  " });

    // Assert
    expect(cree).toEqual({ id: "d2", numero: "CH-2026-0001", nature: "CHARGE", montant: 30 });
    expect(http.appels.at(-1)?.corps).toEqual({ factureId: "f1", denreeIds: ["d"], motif: null });
    await controle.emettre("d2", 0);
    await controle.consignerReponse("d2", { acceptee: false, motif: "Refus" }, 1);
    await controle.consignerReponse("d2", { acceptee: true, motif: "", montantAccepte: "20,5" }, 1);
    await controle.constaterReglement("d2", 2);
    expect(http.appels.slice(-4)).toEqual([{ chemin: `${BASE}/demandes/d2/emission`, corps: undefined, version: 0 },
      { chemin: `${BASE}/demandes/d2/reponse`, corps: { acceptee: false, motif: "Refus", montantAccepte: null }, version: 1 },
      { chemin: `${BASE}/demandes/d2/reponse`, corps: { acceptee: true, motif: null, montantAccepte: 20.5 }, version: 1 },
      { chemin: `${BASE}/demandes/d2/reglement`, corps: undefined, version: 2 }]);
  });

  it("lit et remplace les paramètres du contrôle", async () => {
    // Arrange
    const { http, controle } = gateway();

    // Act
    await controle.remplacerParametres({ tolerancePourcentage: "1,5", toleranceMontant: "5", seuilDoubleControle: "", reponseDemandes: "ACHETEUR" }, 1);

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${BASE}/controle-prix/parametres`,
      corps: { tolerancePourcentage: 1.5, toleranceMontant: 5, seuilDoubleControle: null, reponseDemandes: "ACHETEUR" }, version: 1 });
    expect(await controle.lireParametres()).toEqual(PARAMETRES);
  });

  it("exporte le contrôle filtré en CSV sans envoyer le fournisseur vide", async () => {
    // Arrange
    const { controle } = gateway();

    // Act
    const fichier = await controle.exporterControle({ semaine: "2026-W48", fournisseurId: "", ecartsSeulement: false });

    // Assert
    expect(await fichier.contenu.text()).toBe("Facture;Date");
  });

  it("liste, joint avec son nom et son type, et télécharge les pièces d'une demande", async () => {
    // Arrange
    const { http, controle } = gateway();

    const pieces = await controle.listerPiecesJointes("d/1");
    const fichier = await controle.telechargerPiece("d/1", "p/1");

    // Act
    await Promise.all([controle.joindrePiece("d/1", new File(["%PDF-"], "bon de livraison.pdf", { type: "application/pdf" })),
      controle.joindrePiece("d/1", new File(["?"], "sans-type"))]);

    // Assert
    expect(pieces.map((piece) => piece.nom)).toEqual(["bon.pdf"]);
    expect(http.appels.filter((appel) => appel.chemin.startsWith("DEPOT")).map((appel) => appel.corps)).toEqual([
      { typeMedia: "application/pdf", texte: "%PDF-" }, { typeMedia: "application/octet-stream", texte: "?" }]);
    expect(await fichier.contenu.text()).toBe("%PDF-");
  });
});
