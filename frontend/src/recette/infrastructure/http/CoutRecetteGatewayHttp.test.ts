import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { CoutRecetteGatewayHttp } from "./CoutRecetteGatewayHttp";

const OFFRE = { fournisseurId: "f", fournisseur: "Distribution Nord", articleId: "a", codeProduit: "P-1", format: "Caisse", prix: 52,
  coutUnitaire: 5.2 };
const COUT = { recetteId: "r", nom: "Sauté", typePlatId: "t", version: 1, portions: 10, cout: 6.15, coutParPortion: 0.62, estPartiel: false,
  devise: "EUR", intervalle: "NEUTRE", lignes: [{ rang: 1, denreeId: "d", denree: "Poulet", quantite: 1.5, uniteId: "kg", cout: 5.4,
    cause: null, offre: OFFRE }] };
const PARTIEL = { ...COUT, recetteId: "q", estPartiel: true, intervalle: "INCONNU", lignes: [{ rang: 1, denreeId: "d", cause: "SANS_CONVERSION" },
  { rang: 2, denreeId: "e", cause: null, offre: { ...OFFRE, fournisseur: null } }, { rang: 3, denreeId: "g", cout: 1, offre: null }] };
const VERSION = "/api/v1/couts/recettes/r%2F1/versions/2";

function gateway(reponses: Readonly<Record<string, () => unknown>>) {
  const http = new ClientHttpFactice(reponses);
  return { http, couts: new CoutRecetteGatewayHttp(http) };
}

describe("CoutRecetteGatewayHttp", () => {
  it("lit les sites de la portée", async () => {
    // Arrange
    const { couts } = gateway({ "/api/v1/installations": () => [{ id: "s", code: "NORD", nom: "Camp Nord", estActive: true }] });

    // Act
    const sites = await couts.listerSites();

    // Assert
    expect(sites).toEqual([{ id: "s", code: "NORD", nom: "Camp Nord" }]);
  });

  it("lit les coûts d'une page du bottin en une requête, dans la devise de tenue", async () => {
    // Arrange
    const { http, couts } = gateway({ "/api/v1/couts/recettes/selection?siteId=s&recetteId=r&recetteId=q": () => [COUT, PARTIEL,
      { ...COUT, recetteId: "z", intervalle: null, lignes: null }] });

    // Act
    const lus = await couts.lireCoutsBottin("s", ["r", "q"]);

    // Assert
    expect(http.appels).toHaveLength(1);
    expect(lus[0]).toEqual({ recetteId: "r", portions: 10, cout: 6.15, coutParPortion: 0.62, estPartiel: false, devise: "EUR",
      intervalle: "NEUTRE", lignes: [{ rang: 1, denree: "Poulet", cout: 5.4, cause: null, fournisseur: "Distribution Nord" }] });
    expect(lus[1]).toMatchObject({ intervalle: null, lignes: [{ rang: 1, denree: null, cout: null, cause: "SANS_CONVERSION", fournisseur: null },
      { rang: 2, denree: null, cout: null, cause: "SANS_PRIX", fournisseur: null }, { rang: 3, denree: null, cout: 1, cause: null, fournisseur: null }] });
    expect(lus[2]).toMatchObject({ intervalle: null, lignes: [] });
  });

  it("lit le coût de la version telle que prévue, au lot de base", async () => {
    // Arrange
    const { couts } = gateway({ [`${VERSION}?siteId=s`]: () => ({ cout: COUT, lot: { portions: 10, cout: 6.15 } }) });

    // Act
    const lu = await couts.lireCoutVersion("r/1", 2, { siteId: "s", portions: null, substitutions: {} });

    // Assert
    expect(lu).toMatchObject({ lotPortions: 10, lotCout: 6.15, cout: { recetteId: "r", devise: "EUR" } });
  });

  it("transmet les portions et les composantes choisies, par rang", async () => {
    // Arrange
    const { http, couts } = gateway({ [`${VERSION}?siteId=s&portions=148&substitution=1%3Ad-tofu&substitution=3%3Ad-x`]: () => ({ cout: COUT,
      lot: { portions: 148, cout: 91.02 } }) });

    // Act
    const lu = await couts.lireCoutVersion("r/1", 2, { siteId: "s", portions: 148, substitutions: { 3: "d-x", 1: "d-tofu" } });

    // Assert
    expect(lu.lotCout).toBe(91.02);
    expect(http.appels).toHaveLength(1);
  });
});
