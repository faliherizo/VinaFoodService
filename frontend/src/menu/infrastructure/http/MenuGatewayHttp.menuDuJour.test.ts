import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { MenuGatewayHttp } from "./MenuGatewayHttp";

const MENU_DU_JOUR = "/api/v1/menu/menu-du-jour";

function gateway() {
  const http = new ClientHttpFactice({
    [MENU_DU_JOUR]: () => ({ publie: false, site: null, sites: null, jour: null, aujourdhui: null, precedent: null, suivant: null,
      repas: null }),
    [`${MENU_DU_JOUR}?siteId=s%2F1&jour=2026-12-18`]: () => ({ site: { id: "s/1", nom: "Camp" }, sites: [{ id: "s/1", nom: "Camp" }],
      jour: "2026-12-18", aujourdhui: "2026-12-18", precedent: "2026-12-17", suivant: "2026-12-19", publie: true, repas: [
        { typeRepasId: "t-diner", libelles: { "fr-CA": "Dîner" }, mets: [
          { recetteId: "m1", nom: "Sauté", typePlat: { id: "tp", libelles: { "fr-CA": "Plat" } },
            allergenes: [{ id: "a1", libelles: { "fr-CA": "Lait" }, presence: "TRACES" }] },
          { recetteId: "m2", nom: "Salade", typePlat: null, allergenes: null }] },
        { typeRepasId: "t-souper", libelles: { "fr-CA": "Souper" }, mets: null }] }),
  });
  return new MenuGatewayHttp(http);
}

describe("MenuGatewayHttp — menu du jour (VF-42)", () => {
  it("lit le menu du site et du jour demandés, listes et type de plat absents compris", async () => {
    // Arrange
    const menu = gateway();

    // Act
    const lu = await menu.lireMenuDuJour("s/1", "2026-12-18");

    // Assert
    expect(lu).toEqual({ site: { id: "s/1", nom: "Camp" }, sites: [{ id: "s/1", nom: "Camp" }], jour: "2026-12-18",
      aujourdhui: "2026-12-18", precedent: "2026-12-17", suivant: "2026-12-19", publie: true, repas: [
        { typeRepasId: "t-diner", libelles: { "fr-CA": "Dîner" }, mets: [
          { recetteId: "m1", nom: "Sauté", typePlat: { id: "tp", libelles: { "fr-CA": "Plat" } },
            allergenes: [{ id: "a1", libelles: { "fr-CA": "Lait" }, presence: "TRACES" }] },
          { recetteId: "m2", nom: "Salade", typePlat: null, allergenes: [] }] },
        { typeRepasId: "t-souper", libelles: { "fr-CA": "Souper" }, mets: [] }] });
  });

  it("n'envoie aucun paramètre vide : premier site consultable et aujourd'hui", async () => {
    // Arrange
    const menu = gateway();

    // Act
    const lu = await menu.lireMenuDuJour("", "");

    // Assert
    expect(lu).toEqual({ site: null, sites: [], jour: null, aujourdhui: null, precedent: null, suivant: null, publie: false, repas: [] });
  });
});
