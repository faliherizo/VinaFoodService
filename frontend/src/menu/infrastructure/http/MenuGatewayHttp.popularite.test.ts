import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { MenuGatewayHttp } from "./MenuGatewayHttp";

const CYCLE = "/api/v1/menu/cycles/c%2F1";

function gateway() {
  const http = new ClientHttpFactice({
    [`${CYCLE}/popularites`]: () => ({ date: "2026-12-05", repas: [
      { jour: 1, typeRepasId: "diner", dateReference: "2027-01-04", estimee: true, repli: false, observations: 24,
        mets: [{ recetteId: "m1", typePlatId: "plat", popularite: 61.8 }, { recetteId: "m2" }],
        facteurs: [{ source: "SAISON", retenu: true, valeurs: ["11-20", "02-18"] }, { source: "CONTINGENT", retenu: true }] },
      { jour: 2, typeRepasId: "souper", dateReference: "2027-01-05", estimee: false, repli: true, observations: 0, mets: null,
        facteurs: null }] }),
    "/api/v1/menu/cycles/c%2F2/popularites": () => ({ date: "2026-12-05" }),
  });
  return new MenuGatewayHttp(http);
}

describe("MenuGatewayHttp — popularités prévues (VF-17)", () => {
  it("lit les popularités du cycle, mets sans type ni popularité et listes absentes compris", async () => {
    // Arrange
    const menu = gateway();

    // Act
    const popularites = await menu.lirePopularites("c/1");

    // Assert
    expect(popularites).toEqual({ date: "2026-12-05", repas: [
      { jour: 1, typeRepasId: "diner", dateReference: "2027-01-04", estimee: true, repli: false, observations: 24,
        mets: [{ recetteId: "m1", typePlatId: "plat", popularite: 61.8 }, { recetteId: "m2", typePlatId: null, popularite: null }],
        facteurs: [{ source: "SAISON", retenu: true, valeurs: ["11-20", "02-18"] }, { source: "CONTINGENT", retenu: true, valeurs: [] }] },
      { jour: 2, typeRepasId: "souper", dateReference: "2027-01-05", estimee: false, repli: true, observations: 0, mets: [],
        facteurs: [] }] });
  });

  it("rend une liste de repas vide quand le cycle n'en a aucun", async () => {
    // Arrange
    const menu = gateway();

    // Act
    const popularites = await menu.lirePopularites("c/2");

    // Assert
    expect(popularites).toEqual({ date: "2026-12-05", repas: [] });
  });
});
