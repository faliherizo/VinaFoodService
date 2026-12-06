import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PresencesGatewayHttp } from "./PresencesGatewayHttp";

const POPULARITES = "/api/v1/prevision/popularites";
const PARAMETRES = { strategie: "parts-observees", fenetreJours: 365, ecartSaisonJours: 45, minimumObservations: 5, version: 3 };

describe("PresencesGatewayHttp — popularité (VF-17)", () => {
  it("demande la popularité d'une configuration, chaque type de plat en paramètre répété, et la lit", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      [`${POPULARITES}?siteId=s%2F1&typeRepasId=r&jour=2026-12-05&typesPlat=a&typesPlat=b`]: () => ({ strategie: "parts-observees",
        version: 1, typesPlatDesignes: true,
        typesPlat: [{ id: "a", code: "GRILLADE", libelles: { "fr-CA": "Grillade" }, estEnVigueur: true }, { id: "b", code: "SANTE",
          estEnVigueur: false }],
        configurations: [{ typesPlat: ["a", "b"], observations: 12 }, { observations: 1 }],
        popularite: { jour: "2026-12-05", typeRepasId: "r", typesPlat: ["a", "b"], strategie: "parts-observees", estimee: true,
          repli: false, observations: 12, parts: [{ typePlatId: "a", pourcentage: 61.8, minimum: 55.2, maximum: 68.4 }],
          facteurs: [{ source: "SAISON", retenu: true, valeurs: ["10-23", "01-19"] }, { source: "CONTINGENT", retenu: false }] } }),
    });

    // Act
    const reponse = await new PresencesGatewayHttp(http).lirePopularite({ siteId: "s/1", typeRepasId: "r", jour: "2026-12-05",
      typesPlat: ["a", "b"] });

    // Assert
    expect(reponse.typesPlat).toEqual([{ id: "a", code: "GRILLADE", libelles: { "fr-CA": "Grillade" }, estEnVigueur: true },
      { id: "b", code: "SANTE", libelles: {}, estEnVigueur: false }]);
    expect(reponse.configurations).toEqual([{ typesPlat: ["a", "b"], observations: 12 }, { typesPlat: [], observations: 1 }]);
    expect(reponse.popularite?.parts).toEqual([{ typePlatId: "a", pourcentage: 61.8, minimum: 55.2, maximum: 68.4 }]);
    expect(reponse.popularite?.facteurs).toEqual([{ source: "SAISON", retenu: true, valeurs: ["10-23", "01-19"] },
      { source: "CONTINGENT", retenu: false, valeurs: [] }]);
  });

  it("omet le jour et la configuration absents ; listes et popularité absentes deviennent vides ou nulles", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      [`${POPULARITES}?siteId=s&typeRepasId=r`]: () => ({ strategie: "parts-observees", version: 0, typesPlatDesignes: false }),
    });

    // Act
    const vide = await new PresencesGatewayHttp(http).lirePopularite({ siteId: "s", typeRepasId: "r", jour: "", typesPlat: [] });

    // Assert
    expect(vide).toEqual({ strategie: "parts-observees", version: 0, typesPlatDesignes: false, typesPlat: [], configurations: [],
      popularite: null });
  });

  it("lit une popularité non estimée sans parts ni facteurs", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      [`${POPULARITES}?siteId=s&typeRepasId=x`]: () => ({ strategie: "parts-observees", version: 0, typesPlatDesignes: true,
        popularite: { jour: "2026-12-05", typeRepasId: "x", strategie: "parts-observees", estimee: false, repli: true, observations: 2 } }),
    });

    // Act
    const reponse = await new PresencesGatewayHttp(http).lirePopularite({ siteId: "s", typeRepasId: "x", jour: "", typesPlat: [] });

    // Assert
    expect(reponse.popularite).toEqual({ jour: "2026-12-05", typeRepasId: "x", typesPlat: [], strategie: "parts-observees",
      estimee: false, repli: true, observations: 2, parts: [], facteurs: [] });
  });

  it("lit les paramètres de la popularité et les remplace sur la version lue, champs vides envoyés nuls", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/prevision/popularite/parametres": () => PARAMETRES,
      "PUT /api/v1/prevision/popularite/parametres": () => undefined });
    const gateway = new PresencesGatewayHttp(http);
    const lus = await gateway.lireParametresPopularite();

    // Act
    await gateway.remplacerParametresPopularite({ strategie: " ", fenetreJours: "180", ecartSaisonJours: "", minimumObservations: "4" },
      lus.version);

    // Assert
    expect(lus).toEqual(PARAMETRES);
    expect(http.appels.at(-1)).toEqual({ chemin: "PUT /api/v1/prevision/popularite/parametres",
      corps: { strategie: null, fenetreJours: 180, ecartSaisonJours: null, minimumObservations: 4 }, version: 3 });
  });

  it("envoie la stratégie choisie telle quelle", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "PUT /api/v1/prevision/popularite/parametres": () => undefined });

    // Act
    await new PresencesGatewayHttp(http).remplacerParametresPopularite({ strategie: "parts-observees", fenetreJours: "365",
      ecartSaisonJours: "45", minimumObservations: "5" }, 0);

    // Assert
    expect(http.appels.at(-1)?.corps).toEqual({ strategie: "parts-observees", fenetreJours: 365, ecartSaisonJours: 45,
      minimumObservations: 5 });
  });
});
