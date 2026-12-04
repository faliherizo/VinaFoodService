import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PresencesGatewayHttp } from "./PresencesGatewayHttp";

const PERIODE = { siteId: "s/1", du: "2026-11-16", au: "2026-11-22" };
const REQUETE = "siteId=s%2F1&du=2026-11-16&au=2026-11-22";
const PARAMETRES = { strategie: "contingents", fenetreJours: 14, minimumObservations: 3, version: 2 };

function gateway() {
  const http = new ClientHttpFactice({
    [`/api/v1/prevision/previsions?${REQUETE}`]: () => ({ strategie: "correction-ecarts", version: 2, typesRepasDesignes: true,
      lignes: [{ jour: "2026-11-16", typeRepasId: "r", prevu: 120, prevision: 96, minimum: 90, maximum: 102, strategie: "contingents",
        repli: true }, { jour: "2026-11-15", typeRepasId: "r", prevu: 120, prevision: 120, minimum: 120, maximum: 120, reel: 118,
        ecart: -2, strategie: "contingents", repli: false, facteurs: [{ source: "TRAVAUX", typeId: "t", detail: "effet", valeur: -40,
          effet: -48 }, { source: "CEDULES", detail: "effectif", valeur: 120, effet: 120 }] }] }),
    "PUT /api/v1/prevision/presences-reelles": () => undefined,
    "/api/v1/prevision/types": () => ({ repas: [{ id: "r", code: "DINER", libelles: { "fr-CA": "Dîner" }, estEnVigueur: true },
      { id: "x", code: "SANS", estEnVigueur: false }] }),
    [`/api/v1/prevision/facteurs?${REQUETE}`]: () => [{ id: "f", siteId: "s/1", nature: "TRAVAUX", typeId: "t", du: "2026-11-17",
      au: "2026-11-19", effetPourcentage: -40, description: "Arrêt" }],
    "/api/v1/prevision/facteurs": () => ({ id: "f-2" }),
    "DELETE /api/v1/prevision/facteurs/f%2F1": () => undefined,
    "/api/v1/prevision/parametres": () => PARAMETRES,
    "PUT /api/v1/prevision/parametres": () => undefined,
  });
  return { http, presences: new PresencesGatewayHttp(http) };
}

describe("PresencesGatewayHttp", () => {
  it("lit la prévision du site ; réel, écart et facteurs absents deviennent nuls ou vides", async () => {
    // Arrange
    const { presences } = gateway();

    // Act
    const prevision = await presences.prevoir(PERIODE);

    // Assert
    expect(prevision.lignes[0]).toEqual({ jour: "2026-11-16", typeRepasId: "r", prevu: 120, prevision: 96, minimum: 90, maximum: 102,
      reel: null, ecart: null, strategie: "contingents", repli: true, facteurs: [] });
    expect(prevision.lignes[1]?.facteurs).toEqual([{ source: "TRAVAUX", typeId: "t", detail: "effet", valeur: -40, effet: -48 },
      { source: "CEDULES", typeId: null, detail: "effectif", valeur: 120, effet: 120 }]);
    expect(prevision.lignes[1]?.reel).toBe(118);
  });

  it("rend une prévision sans ligne quand le serveur n'en envoie aucune", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`/api/v1/prevision/previsions?${REQUETE}`]: () => ({ strategie: "contingents", version: 0,
      typesRepasDesignes: false }) });

    // Act
    const prevision = await new PresencesGatewayHttp(http).prevoir(PERIODE);

    // Assert
    expect(prevision).toEqual({ strategie: "contingents", version: 0, typesRepasDesignes: false, lignes: [] });
  });

  it("remplace le réel d'un repas ; les champs vides sont envoyés nuls", async () => {
    // Arrange
    const { http, presences } = gateway();

    // Act
    await presences.saisirPresence({ siteId: "s", jour: "", typeRepasId: " ", nombre: "118" });

    // Assert
    expect(http.appels).toEqual([{ chemin: "PUT /api/v1/prevision/presences-reelles",
      corps: { siteId: "s", jour: null, typeRepasId: null, nombre: 118 } }]);
  });

  it("lit les types désignés ; un rôle absent devient une liste vide", async () => {
    // Arrange
    const { presences } = gateway();

    // Act
    const types = await presences.listerTypes();

    // Assert
    expect(types).toEqual({ repas: [{ id: "r", code: "DINER", libelles: { "fr-CA": "Dîner" }, estEnVigueur: true },
      { id: "x", code: "SANS", libelles: {}, estEnVigueur: false }], travaux: [], evenements: [] });
  });

  it("liste, déclare et retire les facteurs", async () => {
    // Arrange
    const { http, presences } = gateway();
    const facteurs = await presences.listerFacteurs(PERIODE);
    const id = await presences.declarerFacteur({ siteId: "s", nature: "TRAVAUX", typeId: "t", du: "2026-11-17", au: "",
      effetPourcentage: "-40", description: "Arrêt" });

    // Act
    await presences.retirerFacteur("f/1");

    // Assert
    expect(facteurs).toEqual([{ id: "f", siteId: "s/1", nature: "TRAVAUX", typeId: "t", du: "2026-11-17", au: "2026-11-19",
      effetPourcentage: -40, description: "Arrêt" }]);
    expect(id).toBe("f-2");
    expect(http.appels.slice(1)).toEqual([{ chemin: "/api/v1/prevision/facteurs", corps: { siteId: "s", nature: "TRAVAUX", typeId: "t",
      du: "2026-11-17", au: null, effetPourcentage: -40, description: "Arrêt" } }, { chemin: "DELETE /api/v1/prevision/facteurs/f%2F1" }]);
  });

  it("lit les paramètres et les remplace sur la version lue", async () => {
    // Arrange
    const { http, presences } = gateway();
    const lus = await presences.lireParametres();

    // Act
    await presences.remplacerParametres({ strategie: "", fenetreJours: "21", minimumObservations: "" }, lus.version);

    // Assert
    expect(lus).toEqual(PARAMETRES);
    expect(http.appels.at(-1)).toEqual({ chemin: "PUT /api/v1/prevision/parametres",
      corps: { strategie: null, fenetreJours: 21, minimumObservations: null }, version: 2 });
  });
});
