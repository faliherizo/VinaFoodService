import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { CoutGatewayHttp } from "./CoutGatewayHttp";

const OFFRE = { fournisseurId: "f", fournisseur: "Distribution Nord", articleId: "a", codeProduit: "P-1", format: "Caisse 10 kg", prix: 52,
  coutUnitaire: 5.2 };
const COUT = { recetteId: "r", nom: "Sauté", typePlatId: "t", version: 2, portions: 10, cout: 7.87, coutParPortion: 0.79, estPartiel: false,
  devise: "CAD", intervalle: "NEUTRE", lignes: [{ rang: 1, denreeId: "d", denree: "Poulet", quantite: 1.5, uniteId: "kg", cout: 7.8, cause: null, offre: OFFRE }] };

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/installations": () => [{ id: "s", code: "CAMP", nom: "Camp", estActive: true }],
    "/api/v1/recette/references": () => ({ typesPlat: [{ id: "t", code: "CASSEROLE", libelles: null }] }),
    "/api/v1/couts/sites/s%2F1/fournisseurs": () => [{ id: "f", nom: null }],
    "/api/v1/couts/sites/s/fournisseurs?date=2026-12-04": () => [{ id: "f", nom: "Distribution Nord" }],
    "/api/v1/couts/recettes?siteId=s&page=1&taille=20": () => ({ elements: [COUT], page: 1, totalPages: 1 }),
    "/api/v1/couts/recettes?siteId=s&date=2026-12-04&typePlatId=t&page=2&taille=20": () => ({ elements: [{ ...COUT, estPartiel: true,
      intervalle: "INCONNU", lignes: [{ rang: 1, denreeId: "d", cause: "SANS_CONVERSION" }, { rang: 2, denreeId: "e", cause: "AUTRE",
        offre: { ...OFFRE, fournisseur: null, format: null } }] }, { ...COUT, intervalle: null, lignes: null }], page: 2, totalPages: 0 }),
    "/api/v1/couts/intervalles": () => [{ typePlatId: "t", borneBasse: 0.7, borneHaute: 1.2, devise: "EUR", version: 3 }],
    "PUT /api/v1/couts/intervalles/t%2F1": () => undefined,
  });
  return { http, cout: new CoutGatewayHttp(http) };
}

describe("CoutGatewayHttp", () => {
  it("lit les sites et les références du bottin", async () => {
    // Arrange
    const { cout } = gateway();

    // Act
    const [sites, references] = await Promise.all([cout.listerSites(), cout.lireReferences()]);

    // Assert
    expect(sites).toEqual([{ id: "s", code: "CAMP", nom: "Camp" }]);
    expect(references).toEqual({ typesPlat: [{ id: "t", code: "CASSEROLE", libelles: {} }], unites: [] });
  });

  it("lit les fournisseurs du site, avec ou sans date", async () => {
    // Arrange
    const { cout } = gateway();

    // Act
    const [aujourdhui, datee] = await Promise.all([cout.listerFournisseurs("s/1", ""), cout.listerFournisseurs("s", "2026-12-04")]);

    // Assert
    expect(aujourdhui).toEqual([{ id: "f", nom: "" }]);
    expect(datee).toEqual([{ id: "f", nom: "Distribution Nord" }]);
  });

  it("lit une page de coûts complets", async () => {
    // Arrange
    const { cout } = gateway();

    // Act
    const page = await cout.listerCouts({ siteId: "s", date: "", typePlatId: "" }, 1);

    // Assert
    expect(page.elements[0]).toEqual({ ...COUT, lignes: [{ rang: 1, denreeId: "d", denree: "Poulet", quantite: 1.5, uniteId: "kg", cout: 7.8,
      cause: null, offre: { fournisseur: "Distribution Nord", codeProduit: "P-1", format: "Caisse 10 kg", prix: 52, coutUnitaire: 5.2 } }] });
  });

  it("ne lit jamais une ligne sans coût comme chiffrée, même sur une cause ou un intervalle inconnus", async () => {
    // Arrange
    const { cout } = gateway();

    // Act
    const page = await cout.listerCouts({ siteId: "s", date: "2026-12-04", typePlatId: "t" }, 2);

    // Assert
    const [partiel, sansLignes] = page.elements;
    expect(page.totalPages).toBe(1);
    expect(partiel?.intervalle).toBeNull();
    expect(partiel?.lignes).toEqual([
      { rang: 1, denreeId: "d", denree: null, quantite: null, uniteId: null, cout: null, cause: "SANS_CONVERSION", offre: null },
      { rang: 2, denreeId: "e", denree: null, quantite: null, uniteId: null, cout: null, cause: "SANS_PRIX",
        offre: { fournisseur: "", codeProduit: "P-1", format: "", prix: 52, coutUnitaire: 5.2 } }]);
    expect(sansLignes?.lignes).toEqual([]);
  });

  it("lit les bornes des intervalles", async () => {
    // Arrange
    const { cout } = gateway();

    // Act
    const bornes = await cout.listerBornes();

    // Assert
    expect(bornes).toEqual([{ typePlatId: "t", borneBasse: 0.7, borneHaute: 1.2, devise: "EUR", version: 3 }]);
  });

  it("remplace les bornes sur la version lue, saisie à la française", async () => {
    // Arrange
    const { http, cout } = gateway();

    // Act
    await cout.remplacerBornes("t/1", { borneBasse: "0,70", borneHaute: "" }, 3);

    // Assert
    expect(http.appels).toEqual([{ chemin: "PUT /api/v1/couts/intervalles/t%2F1", corps: { borneBasse: 0.7, borneHaute: null }, version: 3 }]);
  });
});
