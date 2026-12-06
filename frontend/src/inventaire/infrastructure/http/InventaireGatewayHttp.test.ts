import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { InventaireGatewayHttp } from "./InventaireGatewayHttp";

const POSITION = { denreeId: "d", code: "FAR", nom: "Farine", unitePrincipaleId: "kg", theorique: 3, valeur: 3.54, coutUnitaire: 1.18,
  dernierComptage: { quantite: 5, le: "2026-11-30T13:00:00Z", ecart: -2, ecartPourcentage: -40, estHorsSeuil: true }, alerte: "ECART_HORS_SEUIL" };
const MOUVEMENT = { id: "m", nature: "AJUSTEMENT", denreeId: "d", nomDenree: "Farine", quantite: -1, uniteId: "kg", coutUnitaire: 1.18,
  valeur: -1.18, motifId: "bris", commentaire: "Sac percé", origine: { type: "PRISE", id: "p" }, auteur: "Marc Tremblay",
  survenuLe: "2026-12-03T13:00:00Z" };
const QV = { quantite: 10, valeur: 11.8 };
const PRISE_RESUME = { id: "p", periodiciteId: "hebdo", etat: "TERMINEE", commenceeLe: "2026-11-30T12:40:00Z", commenceePar: null,
  termineeLe: "2026-11-30T13:40:00Z", comptees: 2, aCompter: 2 };
const PRISE = { ...PRISE_RESUME, etat: "EN_COURS", siteId: "s", aConfirmer: 0, comptageAveugle: true, seuilEcart: 10 };
const LIGNE = { denreeId: "d", code: "FAR", nom: "Farine", unitePrincipaleId: "kg", unites: ["sac", "kg"], quantite: null, aConfirmer: false };

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/inventaire/references": () => ({ motifs: [{ id: "bris", code: "BRIS", libelles: null, estEnVigueur: null }], periodicites: null }),
    "/api/v1/inventaire/parametres": () => ({ seuilEcart: 10, comptageAveugle: true, version: 0 }),
    "PUT /api/v1/inventaire/parametres": () => undefined,
    "/api/v1/inventaire/valeurs": () => [{ siteId: "s", code: "CAMP", nom: "Camp", valeur: 48215, nombreDenrees: 42 }],
    "/api/v1/inventaire/sites/s%2F1": () => ({ siteId: "s/1", valeur: 0, nombreDenrees: 0, nombreNegatifs: 0, nombreHorsSeuil: 0, seuilEcart: 10 }),
    "/api/v1/inventaire/sites/s": () => ({ siteId: "s", valeur: 5, nombreDenrees: 1, nombreNegatifs: 0, nombreHorsSeuil: 1, seuilEcart: 10,
      dernierePrise: { id: "p", periodiciteId: "hebdo", termineeLe: "2026-11-30T13:40:00Z", ecartValeur: -2.36 },
      priseEnCours: { id: "q", periodiciteId: "hebdo", commenceeLe: "2026-12-04T12:40:00Z" } }),
    "/api/v1/inventaire/sites/s/denrees?page=1&taille=20": () => ({ elements: [POSITION,
      { ...POSITION, denreeId: "e", dernierComptage: { ...POSITION.dernierComptage, ecartPourcentage: null }, alerte: "INCONNUE" },
      { ...POSITION, denreeId: "f", dernierComptage: null, alerte: null }], page: 1, totalPages: 1 }),
    "/api/v1/inventaire/sites/s/mouvements?page=2&taille=20": () => ({ elements: [MOUVEMENT,
      { ...MOUVEMENT, id: "n", nature: "NOUVELLE", nomDenree: null, motifId: null, commentaire: null, origine: null, auteur: null }],
      page: 2, totalPages: 2 }),
    "/api/v1/inventaire/sites/s/bilan?du=2026-11-01&au=2026-11-30&page=1&taille=20": () => ({ elements: [{ denreeId: "d", code: "FAR",
      nom: "Farine", unitePrincipaleId: "kg", entrees: QV, utilisations: QV, corrections: QV }], page: 1, totalPages: 1 }),
    "/api/v1/inventaire/sites/s/ajustements": () => ({ id: "m" }),
    "/api/v1/inventaire/sites/s/prises?page=1&taille=20": () => ({ elements: [PRISE_RESUME], page: 1, totalPages: 1 }),
    "/api/v1/inventaire/sites/s/prises": () => ({ id: "q" }),
    "/api/v1/inventaire/prises/q": () => PRISE,
    "/api/v1/inventaire/prises/q/lignes?page=1&taille=20": () => ({ elements: [LIGNE, { ...LIGNE, unites: null, quantite: 3, aConfirmer: true,
      theorique: 20, ecart: -17, ecartPourcentage: -85 }], page: 1, totalPages: 1 }),
    "PUT /api/v1/inventaire/prises/q/lignes/d": () => ({ ...LIGNE, quantite: 2 }),
    "/api/v1/inventaire/prises/q/terminer": () => ({ ...PRISE, etat: "TERMINEE" }),
  });
  return { http, inventaire: new InventaireGatewayHttp(http) };
}

describe("InventaireGatewayHttp", () => {
  it("lit les références, en vigueur par défaut, et les paramètres", async () => {
    // Arrange
    const { inventaire } = gateway();

    // Act
    const [references, parametres] = await Promise.all([inventaire.lireReferences(), inventaire.lireParametres()]);

    // Assert
    expect(references).toEqual({ motifs: [{ id: "bris", code: "BRIS", libelles: {}, estEnVigueur: true }], periodicites: [], unites: [] });
    expect(parametres).toEqual({ seuilEcart: 10, comptageAveugle: true, version: 0 });
  });

  it("lit des références sans motif et une prise dont l'auteur est connu", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/inventaire/references": () => ({ motifs: null, periodicites: [], unites: [{ id: "kg", code: "KG", libelles: { "fr-CA": "kg" },
        estEnVigueur: false }] }),
      "/api/v1/inventaire/sites/s/prises?page=1&taille=20": () => ({ elements: [{ ...PRISE_RESUME, commenceePar: "Marc Tremblay" }], page: 1,
        totalPages: 1 }),
    });
    const inventaire = new InventaireGatewayHttp(http);

    // Act
    const [references, prises] = await Promise.all([inventaire.lireReferences(), inventaire.listerPrises("s", 1)]);

    // Assert
    expect(references).toEqual({ motifs: [], periodicites: [], unites: [{ id: "kg", code: "KG", libelles: { "fr-CA": "kg" }, estEnVigueur: false }] });
    expect(prises.elements[0]?.commenceePar).toBe("Marc Tremblay");
  });

  it("remplace les paramètres sur la version lue, seuil lu à la française", async () => {
    // Arrange
    const { http, inventaire } = gateway();

    // Act
    await inventaire.remplacerParametres({ seuilEcart: " 15 ", comptageAveugle: false }, 3);

    // Assert
    expect(http.appels).toEqual([{ chemin: "PUT /api/v1/inventaire/parametres", corps: { seuilEcart: 15, comptageAveugle: false }, version: 3 }]);
  });

  it("lit la valeur de chaque site et la synthèse d'un site, avec ou sans prise", async () => {
    // Arrange
    const { inventaire } = gateway();

    // Act
    const [valeurs, vide, synthese] = await Promise.all([inventaire.listerValeurs(), inventaire.lireSynthese("s/1"), inventaire.lireSynthese("s")]);

    // Assert
    expect(valeurs).toEqual([{ siteId: "s", code: "CAMP", nom: "Camp", valeur: 48215, nombreDenrees: 42 }]);
    expect(vide.dernierePrise).toBeNull();
    expect(vide.priseEnCours).toBeNull();
    expect(synthese.priseEnCours).toEqual({ id: "q", periodiciteId: "hebdo", commenceeLe: "2026-12-04T12:40:00Z", commenceePar: null });
    expect(synthese.dernierePrise?.ecartValeur).toBe(-2.36);
  });

  it("lit les positions, leur dernier comptage et leur alerte connue", async () => {
    // Arrange
    const { inventaire } = gateway();

    // Act
    const page = await inventaire.listerPositions("s", 1);

    // Assert
    expect(page.elements.map((position) => position.alerte)).toEqual(["ECART_HORS_SEUIL", null, null]);
    expect(page.elements[0]?.dernierComptage).toEqual(POSITION.dernierComptage);
    expect(page.elements[1]?.dernierComptage?.ecartPourcentage).toBeNull();
    expect(page.elements[2]?.dernierComptage).toBeNull();
  });

  it("lit les mouvements ; une nature inconnue devient « autre »", async () => {
    // Arrange
    const { inventaire } = gateway();

    // Act
    const page = await inventaire.listerMouvements("s", { du: "", au: "" }, 2);

    // Assert
    expect(page.elements[0]).toEqual(MOUVEMENT);
    expect(page.elements[1]).toMatchObject({ nature: "AUTRE", nomDenree: null, motifId: null, commentaire: null, origine: null, auteur: null });
    expect(page.totalPages).toBe(2);
  });

  it("lit le bilan de la période", async () => {
    // Arrange
    const { inventaire } = gateway();

    // Act
    const page = await inventaire.lireBilan("s", { du: "2026-11-01", au: "2026-11-30" }, 1);

    // Assert
    expect(page.elements).toEqual([{ denreeId: "d", code: "FAR", nom: "Farine", unitePrincipaleId: "kg", entrees: QV, utilisations: QV,
      corrections: QV }]);
  });

  it("ajoute un ajustement motivé, commentaire vide omis", async () => {
    // Arrange
    const { http, inventaire } = gateway();

    // Act
    const id = await inventaire.ajuster("s", { denreeId: "d", quantite: "−1,5", uniteId: "kg", motifId: "bris", commentaire: "  " });

    // Assert
    expect(id).toBe("m");
    expect(http.appels[0]?.corps).toEqual({ denreeId: "d", quantite: -1.5, uniteId: "kg", motifId: "bris", commentaire: null });
  });

  it("transmet le commentaire de l'ajustement, sans ses espaces de bord", async () => {
    // Arrange
    const { http, inventaire } = gateway();

    // Act
    await inventaire.ajuster("s", { denreeId: "d", quantite: "", uniteId: "kg", motifId: "bris", commentaire: " Sac percé " });

    // Assert
    expect(http.appels[0]?.corps).toEqual({ denreeId: "d", quantite: null, uniteId: "kg", motifId: "bris", commentaire: "Sac percé" });
  });

  it("liste les prises, en commence une et la lit", async () => {
    // Arrange
    const { http, inventaire } = gateway();

    // Act
    const [prises, id, prise] = await Promise.all([inventaire.listerPrises("s", 1), inventaire.commencerPrise("s", "hebdo"),
      inventaire.lirePrise("q")]);

    // Assert
    expect(prises.elements).toEqual([PRISE_RESUME]);
    expect(id).toBe("q");
    expect(http.appels.find((appel) => appel.chemin === "/api/v1/inventaire/sites/s/prises")?.corps).toEqual({ periodiciteId: "hebdo" });
    expect(prise).toEqual(PRISE);
  });

  it("lit les lignes : l'unité principale vient d'abord ; le théorique n'est connu que s'il est rendu", async () => {
    // Arrange
    const { inventaire } = gateway();

    // Act
    const page = await inventaire.listerLignes("q", 1);

    // Assert
    expect(page.elements[0]).toEqual({ ...LIGNE, unites: ["kg", "sac"], theorique: null, ecart: null, ecartPourcentage: null });
    expect(page.elements[1]).toMatchObject({ unites: ["kg"], quantite: 3, aConfirmer: true, theorique: 20, ecart: -17, ecartPourcentage: -85 });
  });

  it("compte un article et termine la prise", async () => {
    // Arrange
    const { http, inventaire } = gateway();

    // Act
    const [ligne, prise] = await Promise.all([inventaire.compter("q", "d", { quantite: "2", uniteId: "kg", confirme: true }),
      inventaire.terminerPrise("q")]);

    // Assert
    expect(ligne.quantite).toBe(2);
    expect(http.appels[0]).toEqual({ chemin: "PUT /api/v1/inventaire/prises/q/lignes/d", corps: { quantite: 2, uniteId: "kg", confirme: true } });
    expect(prise.etat).toBe("TERMINEE");
  });
});
