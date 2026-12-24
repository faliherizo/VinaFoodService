import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { MenuGatewayHttp } from "./MenuGatewayHttp";

const CYCLE = "/api/v1/menu/cycles/c1";

function gateway() {
  const http = new ClientHttpFactice({
    [`${CYCLE}/cout-previsionnel`]: () => ({ date: "2026-12-05", regle: "popularite-observee", cout: 4.5, estPartiel: true, moyenneParJour: 4.5,
      facteurs: { strategie: "popularite-observee", repasParPopularite: 1, repasPartsEgales: 0 }, metsIncomplets: null,
      jours: [{ jour: 1, cout: 4.5, estPartiel: true, repas: [{ typeRepasId: "diner", cout: 4.5, estPartiel: true, ponderation: "POPULARITE",
        choix: [{ recetteId: "saute", substitutions: [{ rang: 3, denreeId: "riz" }, { rang: 1, denreeId: "soya" }], coutParPortion: 4.5,
          estPartiel: false, part: 0.75 },
        { recetteId: "soupe", substitutions: null, coutParPortion: null, estPartiel: true, cause: "SANS_VERSION_ACTIVE", part: 0.25 }] },
      { typeRepasId: "souper", cout: 0, estPartiel: false, choix: null }] }] }),
    "/api/v1/menu/mets/variantes?recetteId=saute&recetteId=soupe": () => [{ recetteId: "saute", version: 2, composantes: [
      { rang: 1, prevue: { id: "lait", nom: "Lait" }, substituts: [{ id: "soya" }] }, { rang: 3, prevue: { id: "farine", nom: "Farine" } }] },
    { recetteId: "soupe", version: 1, composantes: null }],
    "/api/v1/menu/parametres-cout": () => ({ strategie: "popularite-observee", version: 3, appliquee: "parts-egales", strategies: null }),
    "PUT /api/v1/menu/parametres-cout": () => undefined,
    "PUT /api/v1/menu/cycles/c1/repas": () => undefined,
  });
  return { http, menu: new MenuGatewayHttp(http) };
}

describe("MenuGatewayHttp — coûts des menus (VF-89)", () => {
  it("lit le coût de chaque plat servi, sa part et les facteurs du coût par convive", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const cout = await menu.lireCoutPrevisionnel("c1");

    // Assert
    expect(cout.facteurs).toEqual({ strategie: "popularite-observee", repasParPopularite: 1, repasPartsEgales: 0 });
    expect(cout.metsIncomplets).toEqual([]);
    expect(cout.jours[0]?.repas).toEqual([
      { typeRepasId: "diner", cout: 4.5, estPartiel: true, ponderation: "POPULARITE", choix: [
        { recetteId: "saute", substitutions: [{ rang: 1, denreeId: "soya" }, { rang: 3, denreeId: "riz" }], coutParPortion: 4.5, estPartiel: false,
          cause: null, part: 0.75 },
        { recetteId: "soupe", substitutions: [], coutParPortion: null, estPartiel: true, cause: "SANS_VERSION_ACTIVE", part: 0.25 }] },
      { typeRepasId: "souper", cout: 0, estPartiel: false, ponderation: "PARTS_EGALES", choix: [] }]);
  });

  it("lit les gabarits des mets demandés ; un nom ou une liste absents deviennent null ou vides", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const gabarits = await menu.lireVariantesMets(["saute", "soupe"]);

    // Assert
    expect(gabarits).toEqual([{ recetteId: "saute", version: 2, composantes: [
      { rang: 1, prevue: { id: "lait", nom: "Lait" }, substituts: [{ id: "soya", nom: null }] },
      { rang: 3, prevue: { id: "farine", nom: "Farine" }, substituts: [] }] },
    { recetteId: "soupe", version: 1, composantes: [] }]);
  });

  it("lit la stratégie du coût par convive ; une liste absente devient vide", async () => {
    // Arrange
    const { menu } = gateway();

    // Act
    const parametres = await menu.lireParametresCout();

    // Assert
    expect(parametres).toEqual({ strategie: "popularite-observee", version: 3, appliquee: "parts-egales", strategies: [] });
  });

  it("remplace la stratégie du coût par convive sur la version lue", async () => {
    // Arrange
    const { http, menu } = gateway();

    // Act
    await menu.remplacerParametresCout("parts-egales", 3);

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: "PUT /api/v1/menu/parametres-cout", corps: { strategie: "parts-egales" }, version: 3 });
  });

  it("envoie les variantes servies, sauf celles sans substitution", async () => {
    // Arrange
    const { http, menu } = gateway();
    const variantes = [{ recetteId: "saute", substitutions: [{ rang: 1, denreeId: "soya" }] }, { recetteId: "soupe", substitutions: [] }];

    // Act
    await menu.composerRepas("c1", { jour: 1, typeRepasId: "diner", choix: ["saute", "soupe"], variantes, motif: "" }, 2);

    // Assert
    expect(http.appels[0]?.corps).toEqual({ jour: 1, typeRepasId: "diner", choix: ["saute", "soupe"],
      variantes: [{ recetteId: "saute", substitutions: [{ rang: 1, denreeId: "soya" }] }], motif: null });
  });
});
