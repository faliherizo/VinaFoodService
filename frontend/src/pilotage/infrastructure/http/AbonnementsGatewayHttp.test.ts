import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PilotageGatewayHttp } from "./PilotageGatewayHttp";

const AVIS = { id: "a", type: "DATE_LIMITE", siteId: "s", nomSite: "Camp", lien: "/alertes?site=s&type=DATE_LIMITE",
  emisLe: "2026-12-04T13:05:00Z", lu: false };

function client() {
  return new ClientHttpFactice({
    "/api/v1/pilotage/alertes/abonnements/moi": () => ({ cibles: [{ siteId: null, type: "SURPLUS" }, { siteId: "s", type: "METEO" }],
      sites: [{ id: "s", nom: null, types: ["SURPLUS", "METEO"] }, { id: "t", nom: "Cafétéria" }] }),
    "PUT /api/v1/pilotage/alertes/abonnements/moi": () => undefined,
    "/api/v1/pilotage/alertes/abonnements/roles": () => ({ roles: [{ id: "r", nom: "Chef", cibles: [{ siteId: "s", type: "ECART" }] },
      { id: "q", nom: "Gérant" }], sites: [{ id: "s", nom: null }, { id: "t", nom: "Cafétéria" }] }),
    "PUT /api/v1/pilotage/alertes/abonnements/roles/r%2F1": () => undefined,
    "/api/v1/pilotage/alertes/avis?page=2&taille=10": () => ({ avis: { elements: [AVIS, { ...AVIS, id: "b", type: "METEO" }],
      page: 2, totalPages: 2, total: 12 }, nonLus: 3 }),
    "/api/v1/pilotage/alertes/avis?page=1&taille=10": () => ({ avis: { page: 1, totalPages: 1, total: 0 }, nonLus: 0 }),
    "/api/v1/pilotage/alertes/avis/a%2Fb/lecture": () => undefined,
    "/api/v1/pilotage/alertes/avis/non-lus": () => ({ nonLus: 4 }),
  });
}

describe("PilotageGatewayHttp — abonnements et avis d'alertes", () => {
  it("lit mon abonnement en ignorant les types inconnus", async () => {
    // Act
    const abonnement = await new PilotageGatewayHttp(client()).mesAbonnements();

    // Assert
    expect(abonnement).toEqual({ cibles: [{ siteId: null, type: "SURPLUS" }],
      sites: [{ id: "s", nom: "", types: ["SURPLUS"] }, { id: "t", nom: "Cafétéria", types: [] }] });
  });

  it("lit un abonnement vide", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/pilotage/alertes/abonnements/moi": () => ({}) });

    // Act
    const miens = await new PilotageGatewayHttp(http).mesAbonnements();

    // Assert
    expect(miens).toEqual({ cibles: [], sites: [] });
  });

  it("lit des abonnements de rôles vides", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/pilotage/alertes/abonnements/roles": () => ({}) });

    // Act
    const roles = await new PilotageGatewayHttp(http).abonnementsRoles();

    // Assert
    expect(roles).toEqual({ roles: [], sites: [] });
  });

  it("remplace mon abonnement par ses cibles", async () => {
    // Arrange
    const http = client();

    // Act
    await new PilotageGatewayHttp(http).remplacerMesAbonnements([{ siteId: "s", type: "ECART" }, { siteId: null, type: "BUDGET" }]);

    // Assert
    expect(http.appels[0]).toEqual({ chemin: "PUT /api/v1/pilotage/alertes/abonnements/moi",
      corps: { cibles: [{ siteId: "s", type: "ECART" }, { siteId: null, type: "BUDGET" }] } });
  });

  it("lit les abonnements des rôles", async () => {
    // Act
    const abonnements = await new PilotageGatewayHttp(client()).abonnementsRoles();

    // Assert
    expect(abonnements).toEqual({ roles: [{ id: "r", nom: "Chef", cibles: [{ siteId: "s", type: "ECART" }] }, { id: "q", nom: "Gérant", cibles: [] }],
      sites: [{ id: "s", nom: "" }, { id: "t", nom: "Cafétéria" }] });
  });

  it("remplace les abonnements d'un rôle", async () => {
    // Arrange
    const http = client();

    // Act
    await new PilotageGatewayHttp(http).remplacerAbonnementsRole("r/1", []);

    // Assert
    expect(http.appels[0]).toEqual({ chemin: "PUT /api/v1/pilotage/alertes/abonnements/roles/r%2F1", corps: { cibles: [] } });
  });

  it("lit une page de mes avis en ignorant les types inconnus", async () => {
    // Act
    const page = await new PilotageGatewayHttp(client()).mesAvis(2, 10);

    // Assert
    expect(page).toEqual({ avis: [AVIS], page: 2, totalPages: 2, total: 12, nonLus: 3 });
  });

  it("lit une page d'avis vide", async () => {
    // Act
    const vide = await new PilotageGatewayHttp(client()).mesAvis(1, 10);

    // Assert
    expect(vide).toEqual({ avis: [], page: 1, totalPages: 1, total: 0, nonLus: 0 });
  });

  it("marque un avis lu", async () => {
    // Arrange
    const http = client();

    // Act
    await new PilotageGatewayHttp(http).marquerAvisLu("a/b");

    // Assert
    expect(http.appels[0]?.chemin).toBe("/api/v1/pilotage/alertes/avis/a%2Fb/lecture");
  });

  it("lit le nombre de mes avis non lus (VF-56)", async () => {
    // Act
    const nonLus = await new PilotageGatewayHttp(client()).avisNonLus();

    // Assert
    expect(nonLus).toBe(4);
  });

  it("lit mon canal d'avis", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/pilotage/alertes/avis/canal": () => ({ adresse: "chef@exemple.ca", courriel: true, consentiLe: "2026-12-20T15:00:00Z",
        retireLe: null, langue: "en-CA", plafondQuotidien: 6 }),
    });

    // Act
    const canal = await new PilotageGatewayHttp(http).canalAvis();

    // Assert
    expect(canal).toEqual({ adresse: "chef@exemple.ca", courriel: true, consentiLe: "2026-12-20T15:00:00Z", retireLe: null, langue: "en-CA",
      plafondQuotidien: 6 });
  });

  it("tient un canal sans adresse ni langue connue pour l'application seule, en français", async () => {
    // Arrange
    const vide = new ClientHttpFactice({ "/api/v1/pilotage/alertes/avis/canal": () => ({ langue: "es-MX" }) });

    // Act
    const defaut = await new PilotageGatewayHttp(vide).canalAvis();

    // Assert
    expect(defaut).toEqual({ adresse: null, courriel: false, consentiLe: null, retireLe: null, langue: "fr-CA", plafondQuotidien: 4 });
  });

  it("transmet mon choix de canal", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "PUT /api/v1/pilotage/alertes/avis/canal": () => undefined });

    // Act
    await new PilotageGatewayHttp(http).choisirCanalAvis({ courriel: true, consentement: true, langue: "fr-CA" });

    // Assert
    expect(http.appels.map((appel) => [appel.chemin, appel.corps])).toEqual([
      ["PUT /api/v1/pilotage/alertes/avis/canal", { courriel: true, consentement: true, langue: "fr-CA" }],
    ]);
  });

  it("lit le plafond du tenant", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/pilotage/alertes/avis/plafond-courriels": () => ({ plafondQuotidien: 4, minimum: 1, maximum: 24 }),
    });

    // Act
    const plafond = await new PilotageGatewayHttp(http).plafondCourriels();

    // Assert
    expect(plafond).toEqual({ plafondQuotidien: 4, minimum: 1, maximum: 24 });
  });

  it("transmet le plafond du tenant", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "PUT /api/v1/pilotage/alertes/avis/plafond-courriels": () => undefined });

    // Act
    await new PilotageGatewayHttp(http).fixerPlafondCourriels(6);

    // Assert
    expect(http.appels.map((appel) => [appel.chemin, appel.corps])).toEqual([
      ["PUT /api/v1/pilotage/alertes/avis/plafond-courriels", { plafondQuotidien: 6 }],
    ]);
  });
});
