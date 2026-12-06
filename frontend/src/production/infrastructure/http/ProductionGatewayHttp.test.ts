import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { ProductionGatewayHttp } from "./ProductionGatewayHttp";

const BASE = "/api/v1/production";
const PERTE = { id: "pe", jour: "2026-12-03", objet: { nature: "METS", id: "pate", nom: "Pâté chinois" }, quantite: 4.5,
  categorieId: "cat", causeId: "cau", saisieLe: "2026-12-03T18:42:00Z" };

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/installations": () => [{ id: "s", code: "CAMP", nom: "Camp", estActive: true }],
    [`${BASE}/references?siteId=s%2F1`]: () => ({ typesRepas: [{ id: "r", code: "DINER", libelles: { "fr-CA": "Dîner" }, enVigueur: true }],
      lieux: [{ id: "l", code: "CF-1", nom: "Chambre froide" }], categoriesPerte: [{ id: "c", code: "PROD", enVigueur: false }] }),
    [`${BASE}/mets?page=2&taille=10`]: () => ({ elements: [{ id: "m", nom: "Riz pilaf" }], page: 2, taille: 10, total: 11, totalPages: 2 }),
    [`${BASE}/denrees?texte=lait`]: () => [{ id: "d", nom: "Lait 2 %", unitePrincipaleId: "u-l" }],
    [`${BASE}/journee?siteId=s&jour=2026-12-03`]: () => ({ siteId: "s", jour: "2026-12-03", seuilEcartPourcentage: 10,
      productions: [{ id: "p", typeRepasId: "r", recetteId: "pate", nomMets: "Pâté", planifiee: 62, produite: 60, ecartPourcentage: -3,
        etat: "PRODUIT", saisiePar: "chef", saisieLe: "2026-12-03T17:00:00Z" }] }),
    [`PUT ${BASE}/productions`]: () => undefined,
    [`${BASE}/surplus?siteId=s&jour=2026-12-03&page=1&taille=10`]: () => ({ elements: [{ id: "su", jour: "2026-12-03", typeRepasId: "r",
      recetteId: "riz", nomMets: "Riz", portions: 12, utiliserAuPlusTard: "2026-12-05", lieuId: "l", reemploi: "AUCUN_PROPOSE" }],
    page: 1, taille: 10, total: 1, totalPages: 1 }),
    [`${BASE}/surplus`]: () => ({ id: "su-2" }),
    [`${BASE}/pertes?siteId=s&du=2026-12-03&au=2026-12-03&page=1&taille=10`]: () => ({ page: 1, taille: 10, total: 2, totalPages: 1,
      elements: [PERTE, { ...PERTE, id: "pe-2", typeRepasId: "r", uniteId: "u", lieuId: "l", commentaire: "Bac", valeur: 12.5,
        valeurPartielle: true, depassementConfirme: true, correction: { perteId: "pe", motif: "Erreur" } }] }),
    [`${BASE}/pertes`]: () => ({ id: "pe-3" }),
    [`${BASE}/pertes/pe%2F1/corrections`]: () => ({ id: "pe-4" }),
    [`${BASE}/parametres`]: () => ({ seuilEcartPourcentage: 10, dureeConservationSurplusJours: 2, version: 3 }),
    [`PUT ${BASE}/parametres`]: () => undefined,
    ["/api/v1/prevision/quantites?siteId=s&typeRepasId=r&jour=2026-12-03&recettes=a&recettes=b"]: () => ({ menuPublie: true,
      frequentation: { prevision: 40, minimum: 36, maximum: 44, repli: false },
      mets: [{ recetteId: "a", nom: "Sauté", auMenu: true, quantite: { portions: 33, minimum: 30, maximum: 36,
        strategie: "consommation-observee", repli: false, facteurs: [{ source: "POPULARITE", retenu: true, valeur: 75, effet: -7,
          observations: 4 }] } }, { recetteId: "b", auMenu: false, quantite: { portions: 1, minimum: 1, maximum: 1,
        strategie: "parts-prevues", repli: true } }, { recetteId: "c", auMenu: true }] }),
    ["/api/v1/prevision/quantites?siteId=s&typeRepasId=r&jour=2026-12-04"]: () => ({ menuPublie: false, frequentation: null }),
  });
  return { http, production: new ProductionGatewayHttp(http) };
}

describe("ProductionGatewayHttp", () => {
  it("lit les sites de la portée", async () => {
    // Arrange
    const { production } = gateway();

    // Act
    const sites = await production.listerSites();

    // Assert
    expect(sites).toEqual([{ id: "s", code: "CAMP", nom: "Camp", estActif: true }]);
  });

  it("lit les références du site ; listes absentes vides, libellés absents vides", async () => {
    // Arrange
    const { production } = gateway();

    // Act
    const references = await production.references("s/1");

    // Assert
    expect(references).toEqual({ typesRepas: [{ id: "r", code: "DINER", libelles: { "fr-CA": "Dîner" }, estEnVigueur: true }],
      categoriesPerte: [{ id: "c", code: "PROD", libelles: {}, estEnVigueur: false }], causesPerte: [], unites: [],
      lieux: [{ id: "l", code: "CF-1", nom: "Chambre froide", typeId: null }], cataloguesManquants: [] });
  });

  it("lit une page de mets et les denrées recherchées", async () => {
    // Arrange
    const { production } = gateway();

    // Act
    const mets = await production.mets(2);

    // Assert
    expect(mets).toEqual({ elements: [{ id: "m", nom: "Riz pilaf" }], page: 2, totalPages: 2 });
    expect(await production.denrees("lait")).toEqual([{ id: "d", nom: "Lait 2 %", unitePrincipaleId: "u-l" }]);
  });

  it("lit la journée ; quantités et motif absents deviennent nuls", async () => {
    // Arrange
    const { production } = gateway();

    // Act
    const journee = await production.journee("s", "2026-12-03");

    // Assert
    expect(journee.productions[0]).toEqual({ id: "p", typeRepasId: "r", recetteId: "pate", nomMets: "Pâté", planifiee: 62, produite: 60,
      servie: null, ecartPourcentage: -3, motifEcart: null, etat: "PRODUIT", saisiePar: "chef", saisieLe: "2026-12-03T17:00:00Z" });
  });

  it("rend une journée sans production quand le serveur n'en envoie aucune", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${BASE}/journee?siteId=s&jour=2026-12-03`]: () => ({ siteId: "s", jour: "2026-12-03",
      seuilEcartPourcentage: 5 }) });

    // Act
    const journee = await new ProductionGatewayHttp(http).journee("s", "2026-12-03");

    // Assert
    expect(journee.productions).toEqual([]);
  });

  it("rend des listes vides quand le serveur omet les références, les éléments d'une page, et garde servie et motif présents", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      [`${BASE}/references?siteId=s`]: () => ({ unites: [{ id: "u", code: "L", libelles: {}, enVigueur: true }],
        cataloguesManquants: ["production.types-repas"] }),
      [`${BASE}/surplus?siteId=s&jour=2026-12-03&page=1&taille=10`]: () => ({ page: 1, taille: 10, total: 0, totalPages: 1 }),
      [`${BASE}/journee?siteId=s&jour=2026-12-03`]: () => ({ siteId: "s", jour: "2026-12-03", seuilEcartPourcentage: 5,
        productions: [{ id: "p", typeRepasId: "r", recetteId: "pate", nomMets: "Pâté", planifiee: 10, produite: 8, servie: 7,
          ecartPourcentage: -20, motifEcart: "Bris", etat: "SERVI", saisiePar: "chef", saisieLe: "2026-12-03T17:00:00Z" }] }),
    });
    const production = new ProductionGatewayHttp(http);

    // Act
    const references = await production.references("s");

    // Assert
    expect(references).toEqual({ typesRepas: [], categoriesPerte: [], causesPerte: [], lieux: [],
      unites: [{ id: "u", code: "L", libelles: {}, estEnVigueur: true }], cataloguesManquants: ["production.types-repas"] });
    expect((await production.surplus("s", "2026-12-03", 1)).elements).toEqual([]);
    expect((await production.journee("s", "2026-12-03")).productions[0]).toMatchObject({ servie: 7, motifEcart: "Bris" });
  });

  it("enregistre la production d'un repas : nombres lus avec la virgule, champs vides nuls", async () => {
    // Arrange
    const { http, production } = gateway();

    // Act
    await production.enregistrerProduction({ siteId: "s", jour: "2026-12-03", typeRepasId: "", lignes: [{ recetteId: "pate",
      nomMets: "Pâté", planifiee: "62", produite: "59,5", servie: " ", motifEcart: " Bris " }] });

    // Assert
    expect(http.appels[0]).toEqual({ chemin: `PUT ${BASE}/productions`, corps: { siteId: "s", jour: "2026-12-03", typeRepasId: null,
      lignes: [{ recetteId: "pate", planifiee: 62, produite: 59.5, servie: null, motifEcart: "Bris" }] } });
  });

  it("lit les surplus du jour et enregistre un surplus sans date limite", async () => {
    // Arrange
    const { http, production } = gateway();

    // Act
    const surplus = await production.surplus("s", "2026-12-03", 1);

    // Assert
    expect(surplus.elements[0]?.nomLieu).toBeNull();
    expect(await production.enregistrerSurplus({ siteId: "s", jour: "2026-12-03", typeRepasId: "r", recetteId: "riz", portions: "12",
      utiliserAuPlusTard: "", lieuId: "l" })).toBe("su-2");
    expect(http.appels.at(-1)?.corps).toEqual({ siteId: "s", jour: "2026-12-03", typeRepasId: "r", recetteId: "riz", portions: 12,
      utiliserAuPlusTard: null, lieuId: "l" });
  });

  it("lit les pertes du jour ; champs facultatifs absents nuls ou faux", async () => {
    // Arrange
    const { production } = gateway();

    // Act
    const pertes = await production.pertes("s", "2026-12-03", 1);

    // Assert
    expect(pertes.elements[0]).toEqual({ ...PERTE, typeRepasId: null, uniteId: null, lieuId: null, commentaire: null, valeur: null,
      valeurPartielle: false, depassementConfirme: false, correction: null });
    expect(pertes.elements[1]).toMatchObject({ uniteId: "u", valeur: 12.5, valeurPartielle: true, depassementConfirme: true,
      correction: { perteId: "pe", motif: "Erreur" } });
  });

  it("enregistre une perte puis sa correction motivée", async () => {
    // Arrange
    const { http, production } = gateway();

    // Act
    const id = await production.enregistrerPerte({ siteId: "s", jour: "2026-12-03", typeRepasId: "", nature: "METS", objetId: "pate",
      quantite: "4,5", categorieId: "cat", causeId: "cau", lieuId: "", commentaire: "", confirmerDepassement: true });

    // Assert
    expect(id).toBe("pe-3");
    expect(http.appels.at(-1)?.corps).toEqual({ siteId: "s", jour: "2026-12-03", typeRepasId: null, objet: { nature: "METS", id: "pate" },
      quantite: 4.5, categorieId: "cat", causeId: "cau", lieuId: null, commentaire: null, confirmerDepassement: true });
    expect(await production.corrigerPerte({ perteId: "pe/1", quantite: "0", categorieId: "cat", causeId: "cau", motif: "Doublon",
      confirmerDepassement: false })).toBe("pe-4");
    expect(http.appels.at(-1)?.corps).toEqual({ quantite: 0, categorieId: "cat", causeId: "cau", motif: "Doublon",
      confirmerDepassement: false });
  });

  it("lit les paramètres et les remplace sur la version lue", async () => {
    // Arrange
    const { http, production } = gateway();

    // Act
    const parametres = await production.lireParametres();

    // Assert
    expect(parametres).toEqual({ seuilEcartPourcentage: 10, dureeConservationSurplusJours: 2, version: 3 });
    await production.remplacerParametres({ seuilEcartPourcentage: "15", dureeConservationSurplusJours: "" }, 3);
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${BASE}/parametres`, corps: { seuilEcartPourcentage: 15,
      dureeConservationSurplusJours: null }, version: 3 });
  });

  it("lit la recommandation d'un repas auprès de la prévision, chaque mets planifié en paramètre répété", async () => {
    // Arrange
    const { production } = gateway();

    // Act
    const recommandation = await production.recommandation({ siteId: "s", jour: "2026-12-03", typeRepasId: "r", recettes: ["a", "b"] });

    // Assert
    expect(recommandation).toEqual({ menuPublie: true, presences: { prevision: 40, minimum: 36, maximum: 44, repli: false }, mets: [
      { recetteId: "a", nom: "Sauté", auMenu: true, quantite: { portions: 33, minimum: 30, maximum: 36, strategie: "consommation-observee",
        repli: false, facteurs: [{ source: "POPULARITE", retenu: true, valeur: 75, effet: -7, observations: 4 }] } },
      { recetteId: "b", nom: null, auMenu: false, quantite: { portions: 1, minimum: 1, maximum: 1, strategie: "parts-prevues", repli: true,
        facteurs: [] } },
      { recetteId: "c", nom: null, auMenu: true, quantite: null }] });
  });

  it("lit un repas non prévu, sans mets", async () => {
    // Arrange
    const { production } = gateway();

    // Act
    const recommandation = await production.recommandation({ siteId: "s", jour: "2026-12-04", typeRepasId: "r", recettes: [] });

    // Assert
    expect(recommandation).toEqual({ menuPublie: false, presences: null, mets: [] });
  });
});
