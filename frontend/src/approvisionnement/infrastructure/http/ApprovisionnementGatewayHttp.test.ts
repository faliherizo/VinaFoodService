import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { ApprovisionnementGatewayHttp } from "./ApprovisionnementGatewayHttp";

const RESUME = { id: "c", numero: "C-2026-0001", siteId: "s", site: "Camp Nord", fournisseurId: "f", fournisseur: "Distribution Nord",
  livraisonLe: "2026-12-07", etat: "BROUILLON", montant: 110.9, lignes: 2, statut: "BROUILLON" };
const LIGNE = { denreeId: "d", denree: "Poulet", uniteId: "kg", articleId: "a", codeProduit: "N-1", format: "Caisse de 18 kg", facteur: 18,
  besoinMenus: 9, stock: 0, enAttente: 0, net: 9, proposee: 1, quantite: 1, prix: 89.5, montant: 89.5 };
const ACTE = { par: "chef", le: "2026-12-05T14:00:00Z" };

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/installations": () => [{ id: "s", code: "NORD", nom: "Camp Nord", estActive: true }],
    "/api/v1/recette/references": () => ({ unites: [{ id: "kg", code: "KG", libelles: null }] }),
    "/api/v1/approvisionnement/sites/s%2F1/fournisseurs?jour=2026-12-07": () => [{ id: "f", nom: null }],
    "/api/v1/approvisionnement/sites/s/fournisseurs": () => [{ id: "f", nom: "Distribution Nord" }],
    "/api/v1/approvisionnement/commandes?page=1&taille=20": () => ({ elements: [RESUME], page: 1, totalPages: 1 }),
    "/api/v1/approvisionnement/commandes?siteId=s&fournisseurId=f&statut=ENVOI_EN_ECHEC&page=2&taille=20": () => ({
      elements: [{ ...RESUME, site: null, fournisseur: null, etat: "RECUE", statut: "PERDUE" }, { ...RESUME, statut: null }], page: 2,
      totalPages: 2 }),
    "/api/v1/approvisionnement/commandes": () => ({ id: "c", numero: "C-2026-0001" }),
    "/api/v1/approvisionnement/commandes/c": () => ({ commande: RESUME, du: "2026-12-07", au: "2026-12-13", version: 3, preparation: ACTE,
      soumission: ACTE, decision: null, commentaire: null, envoyeeLe: null, lignes: [LIGNE, { ...LIGNE, denreeId: "e", denree: null,
        format: null }] }),
    "/api/v1/approvisionnement/commandes/x": () => ({ commande: { ...RESUME, etat: "CONFIRMEE", statut: "CONFIRMEE" }, du: "2026-12-07",
      au: "2026-12-13", version: 7, preparation: ACTE, avenant: 1, confirmation: { origine: "FOURNISSEUR", ...ACTE },
      annulation: { motif: "Fermeture", ...ACTE }, echecsEnvoi: [{ canal: "API", le: ACTE.le }, { canal: "FAX", le: ACTE.le }],
      avenants: [{ numero: 1, motif: "Moins de lait", ...ACTE, lignes: [{ denreeId: "d", denree: null, avant: 2, apres: 1 }] },
        { numero: 0, motif: "Ancien", ...ACTE }] }),
    "/api/v1/approvisionnement/commandes/y": () => ({ commande: RESUME, du: "2026-12-07", au: "2026-12-13", version: 1, preparation: ACTE,
      confirmation: { origine: "INTERNE", ...ACTE }, annulation: null }),
    "/api/v1/approvisionnement/commandes/c/confirmation": () => undefined,
    "/api/v1/approvisionnement/commandes/c/annulation": () => undefined,
    "/api/v1/approvisionnement/commandes/c/avenants": () => ({ numero: 2 }),
    "/api/v1/approvisionnement/commandes/c/renvoi": () => undefined,
    "/api/v1/approvisionnement/commandes/v": () => ({ commande: RESUME, du: "2026-12-07", au: "2026-12-13", version: 0, preparation: ACTE }),
    "PUT /api/v1/approvisionnement/commandes/c/lignes/d%2F1": () => undefined,
    "/api/v1/approvisionnement/commandes/c/soumission": () => undefined,
    "/api/v1/approvisionnement/commandes/c/validation": () => undefined,
    "/api/v1/approvisionnement/commandes/c/retour": () => undefined,
    "/api/v1/approvisionnement/commandes/c/bon?langue=en-CA": () => "%PDF",
    "/api/v1/approvisionnement/fournisseurs/f/canal": () => ({ courriel: null, version: 0 }),
    "PUT /api/v1/approvisionnement/fournisseurs/f/canal": () => undefined,
  });
  return { http, approvisionnement: new ApprovisionnementGatewayHttp(http) };
}

describe("ApprovisionnementGatewayHttp", () => {
  it("lit les sites, les unités et les fournisseurs du site", async () => {
    // Arrange
    const { approvisionnement } = gateway();

    // Act
    const [sites, unites, fournisseurs, aujourdhui] = await Promise.all([approvisionnement.listerSites(),
      approvisionnement.listerUnites(), approvisionnement.listerFournisseurs("s/1", "2026-12-07"),
      approvisionnement.listerFournisseurs("s", "")]);

    // Assert
    expect(sites).toEqual([{ id: "s", code: "NORD", nom: "Camp Nord" }]);
    expect(unites).toEqual([{ id: "kg", code: "KG", libelles: {} }]);
    expect(fournisseurs).toEqual([{ id: "f", nom: "" }]);
    expect(aujourdhui).toEqual([{ id: "f", nom: "Distribution Nord" }]);
  });

  it("lit les unités absentes comme une liste vide", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/recette/references": () => ({}) });

    // Act
    const unites = await new ApprovisionnementGatewayHttp(http).listerUnites();

    // Assert
    expect(unites).toEqual([]);
  });

  it("lit une page de commandes, filtrée ou non, et tolère un état inconnu", async () => {
    // Arrange
    const { approvisionnement } = gateway();

    // Act
    const [toutes, filtrees] = await Promise.all([
      approvisionnement.listerCommandes({ siteId: "", fournisseurId: "", statut: "" }, 1),
      approvisionnement.listerCommandes({ siteId: "s", fournisseurId: "f", statut: "ENVOI_EN_ECHEC" }, 2)]);

    // Assert
    expect(toutes).toEqual({ elements: [RESUME], page: 1, totalPages: 1 });
    expect(filtrees.elements).toEqual([{ ...RESUME, site: "", fournisseur: "", etat: "INCONNU", statut: "INCONNU" }, RESUME]);
  });

  it("prépare une commande et envoie les champs vides comme absents", async () => {
    // Arrange
    const { http, approvisionnement } = gateway();

    // Act
    const id = await approvisionnement.preparerCommande({ siteId: "s", fournisseurId: "", du: "2026-12-07", au: "2026-12-13",
      livraisonLe: "" });

    // Assert
    expect(id).toBe("c");
    expect(http.appels).toEqual([{ chemin: "/api/v1/approvisionnement/commandes", corps: { siteId: "s", fournisseurId: null,
      du: "2026-12-07", au: "2026-12-13", livraisonLe: null } }]);
  });

  it("lit le détail d'une commande, avec ou sans lignes ni actes", async () => {
    // Arrange
    const { approvisionnement } = gateway();

    // Act
    const [commande, vide] = await Promise.all([approvisionnement.lireCommande("c"), approvisionnement.lireCommande("v")]);

    // Assert
    expect(commande).toMatchObject({ numero: "C-2026-0001", etat: "BROUILLON", version: 3, preparation: ACTE, soumission: ACTE,
      decision: null, commentaire: null, envoyeeLe: null });
    expect(commande.lignesCommandees).toEqual([
      { denreeId: "d", denree: "Poulet", uniteId: "kg", codeProduit: "N-1", format: "Caisse de 18 kg", facteur: 18, besoinMenus: 9,
        stock: 0, enAttente: 0, net: 9, proposee: 1, quantite: 1, prix: 89.5, montant: 89.5 },
      { denreeId: "e", denree: "", uniteId: "kg", codeProduit: "N-1", format: "", facteur: 18, besoinMenus: 9, stock: 0, enAttente: 0,
        net: 9, proposee: 1, quantite: 1, prix: 89.5, montant: 89.5 }]);
    expect(vide).toMatchObject({ soumission: null, decision: null, commentaire: null, envoyeeLe: null, lignesCommandees: [], avenant: 0,
      confirmation: null, annulation: null, echecsEnvoi: [], avenants: [] });
  });

  it("lit le cycle d'une commande envoyée : avenants, confirmation, annulation et échecs d'envoi (VF-92)", async () => {
    // Arrange
    const { approvisionnement } = gateway();

    // Act
    const [commande, interne] = await Promise.all([approvisionnement.lireCommande("x"), approvisionnement.lireCommande("y")]);

    // Assert
    expect(commande).toMatchObject({ etat: "CONFIRMEE", statut: "CONFIRMEE", avenant: 1,
      confirmation: { origine: "FOURNISSEUR", ...ACTE }, annulation: { motif: "Fermeture", ...ACTE },
      echecsEnvoi: [{ canal: "API", le: ACTE.le }, { canal: "INCONNU", le: ACTE.le }],
      avenants: [{ numero: 1, motif: "Moins de lait", ...ACTE, lignes: [{ denreeId: "d", denree: "", avant: 2, apres: 1 }] },
        { numero: 0, motif: "Ancien", ...ACTE, lignes: [] }] });
    expect(interne).toMatchObject({ confirmation: { origine: "INTERNE", ...ACTE }, annulation: null });
  });

  it("établit un avenant et rend son numéro (VF-92)", async () => {
    // Arrange
    const { http, approvisionnement } = gateway();

    // Act
    const numero = await approvisionnement.etablirAvenant("c", { motif: "Moins de lait", lignes: [{ denreeId: "d", quantite: 1 }] }, 8);

    // Assert
    expect(numero).toBe(2);
    expect(http.appels).toEqual([{ chemin: "/api/v1/approvisionnement/commandes/c/avenants",
      corps: { motif: "Moins de lait", lignes: [{ denreeId: "d", quantite: 1 }] }, version: 8 }]);
  });

  it.each([
    { action: "modifie une quantité", agir: (a: ApprovisionnementGatewayHttp) => a.modifierQuantite("c", "d/1", 2.5, 3),
      appel: { chemin: "PUT /api/v1/approvisionnement/commandes/c/lignes/d%2F1", corps: { quantite: 2.5 }, version: 3 } },
    { action: "soumet", agir: (a: ApprovisionnementGatewayHttp) => a.soumettreCommande("c", 4),
      appel: { chemin: "/api/v1/approvisionnement/commandes/c/soumission", corps: undefined, version: 4 } },
    { action: "valide", agir: (a: ApprovisionnementGatewayHttp) => a.validerCommande("c", 5),
      appel: { chemin: "/api/v1/approvisionnement/commandes/c/validation", corps: undefined, version: 5 } },
    { action: "retourne", agir: (a: ApprovisionnementGatewayHttp) => a.retournerCommande("c", "Réduisez le lait.", 6),
      appel: { chemin: "/api/v1/approvisionnement/commandes/c/retour", corps: { commentaire: "Réduisez le lait." }, version: 6 } },
    { action: "confirme", agir: (a: ApprovisionnementGatewayHttp) => a.confirmerCommande("c", 7),
      appel: { chemin: "/api/v1/approvisionnement/commandes/c/confirmation", corps: undefined, version: 7 } },
    { action: "annule", agir: (a: ApprovisionnementGatewayHttp) => a.annulerCommande("c", "Camp fermé", 7),
      appel: { chemin: "/api/v1/approvisionnement/commandes/c/annulation", corps: { motif: "Camp fermé" }, version: 7 } },
    { action: "renvoie", agir: (a: ApprovisionnementGatewayHttp) => a.renvoyerBon("c", 9),
      appel: { chemin: "/api/v1/approvisionnement/commandes/c/renvoi", corps: undefined, version: 9 } },
  ])("$action la commande en envoyant la version lue", async ({ agir, appel }) => {
    // Arrange
    const { http, approvisionnement } = gateway();

    // Act
    await agir(approvisionnement);

    // Assert
    expect(http.appels).toEqual([appel]);
  });

  it("télécharge le bon dans la langue demandée", async () => {
    // Arrange
    const { approvisionnement } = gateway();

    // Act
    const fichier = await approvisionnement.telechargerBon("c", "en-CA");

    // Assert
    expect(await fichier.contenu.text()).toBe("%PDF");
  });

  it("lit le canal d'un fournisseur, un courriel absent valant portail seulement", async () => {
    // Arrange
    const { approvisionnement } = gateway();

    // Act
    const canal = await approvisionnement.lireCanal("f");

    // Assert
    expect(canal).toEqual({ courriel: "", version: 0 });
  });

  it.each([
    { courriel: "", corps: { courriel: null } },
    { courriel: "commandes@nord.example", corps: { courriel: "commandes@nord.example" } },
  ])("règle le canal d'un fournisseur avec « $courriel »", async ({ courriel, corps }) => {
    // Arrange
    const { http, approvisionnement } = gateway();

    // Act
    await approvisionnement.reglerCanal("f", courriel, 1);

    // Assert
    expect(http.appels).toEqual([{ chemin: "PUT /api/v1/approvisionnement/fournisseurs/f/canal", corps, version: 1 }]);
  });
});
