import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PresencesGatewayHttp } from "./PresencesGatewayHttp";

const QUANTITES = "/api/v1/prevision/quantites";
const PARAMETRES = { strategie: "consommation-observee", fenetreJours: 56, minimumObservations: 5, deduireSurplus: false, version: 3 };

describe("PresencesGatewayHttp — quantités (VF-18)", () => {
  it("demande les quantités d'un repas, chaque mets ajouté en paramètre répété, et les lit", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      [`${QUANTITES}?siteId=s%2F1&typeRepasId=r&jour=2026-12-05&recettes=a&recettes=b`]: () => ({ strategie: "consommation-observee",
        version: 2, deduireSurplus: true, jour: "2026-12-05", typeRepasId: "r", menuPublie: true,
        frequentation: { prevision: 40, minimum: 36, maximum: 44, strategie: "contingents", repli: true,
          facteurs: [{ source: "CEDULES", detail: "effectif", valeur: 40, effet: 40 }] },
        mets: [{ recetteId: "a", nom: "Sauté", typePlatId: "t", auMenu: true, quantite: { portions: 33, minimum: 30, maximum: 36, part: 75,
          strategie: "consommation-observee", repli: false,
          facteurs: [{ source: "FREQUENTATION", retenu: true, valeur: 40, effet: 40, observations: 0 }] } },
        { recetteId: "b", auMenu: false }] }),
    });

    // Act
    const reponse = await new PresencesGatewayHttp(http).lireQuantites({ siteId: "s/1", typeRepasId: "r", jour: "2026-12-05",
      recettes: ["a", "b"] });

    // Assert
    expect(reponse.frequentation).toEqual({ prevision: 40, minimum: 36, maximum: 44, strategie: "contingents", repli: true,
      facteurs: [{ source: "CEDULES", typeId: null, detail: "effectif", valeur: 40, effet: 40 }] });
    expect(reponse.mets).toEqual([
      { recetteId: "a", nom: "Sauté", typePlatId: "t", auMenu: true, quantite: { portions: 33, minimum: 30, maximum: 36, part: 75,
        strategie: "consommation-observee", repli: false,
        facteurs: [{ source: "FREQUENTATION", retenu: true, valeur: 40, effet: 40, observations: 0 }] } },
      { recetteId: "b", nom: null, typePlatId: null, auMenu: false, quantite: null }]);
    expect(reponse.deduireSurplus).toBe(true);
  });

  it("omet le jour absent ; fréquentation, mets et facteurs absents deviennent nuls ou vides", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      [`${QUANTITES}?siteId=s&typeRepasId=r`]: () => ({ strategie: "parts-prevues", version: 0, deduireSurplus: false,
        jour: "2026-12-06", typeRepasId: "r", menuPublie: false, frequentation: null }),
      [`${QUANTITES}?siteId=s&typeRepasId=x`]: () => ({ strategie: "parts-prevues", version: 0, deduireSurplus: false,
        jour: "2026-12-06", typeRepasId: "x", menuPublie: true,
        frequentation: { prevision: 1, minimum: 1, maximum: 1, strategie: "contingents", repli: false },
        mets: [{ recetteId: "c", auMenu: true, quantite: { portions: 1, minimum: 1, maximum: 1, part: 100, strategie: "parts-prevues",
          repli: true } }] }),
    });
    const gateway = new PresencesGatewayHttp(http);
    const sansMenu = await gateway.lireQuantites({ siteId: "s", typeRepasId: "r", jour: "", recettes: [] });

    // Act
    const sansFacteurs = await gateway.lireQuantites({ siteId: "s", typeRepasId: "x", jour: "", recettes: [] });

    // Assert
    expect(sansMenu.frequentation).toBeNull();
    expect(sansMenu.mets).toEqual([]);
    expect(sansFacteurs.frequentation?.facteurs).toEqual([]);
    expect(sansFacteurs.mets[0]?.quantite?.facteurs).toEqual([]);
  });

  it("lit les paramètres des quantités et les remplace sur la version lue, champs vides envoyés nuls", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/prevision/quantites/parametres": () => PARAMETRES,
      "PUT /api/v1/prevision/quantites/parametres": () => undefined });
    const gateway = new PresencesGatewayHttp(http);
    const lus = await gateway.lireParametresQuantites();

    // Act
    await gateway.remplacerParametresQuantites({ strategie: " ", fenetreJours: "28", minimumObservations: "", deduireSurplus: "" },
      lus.version);

    // Assert
    expect(lus).toEqual(PARAMETRES);
    expect(http.appels.at(-1)).toEqual({ chemin: "PUT /api/v1/prevision/quantites/parametres",
      corps: { strategie: null, fenetreJours: 28, minimumObservations: null, deduireSurplus: null }, version: 3 });
  });

  it("envoie la stratégie et la déduction choisies", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "PUT /api/v1/prevision/quantites/parametres": () => undefined });

    // Act
    await new PresencesGatewayHttp(http).remplacerParametresQuantites({ strategie: "parts-prevues", fenetreJours: "56",
      minimumObservations: "5", deduireSurplus: "non" }, 0);

    // Assert
    expect(http.appels.at(-1)?.corps).toEqual({ strategie: "parts-prevues", fenetreJours: 56, minimumObservations: 5,
      deduireSurplus: false });
  });
});
