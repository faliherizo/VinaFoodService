import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { IncidentGatewayHttp } from "./IncidentGatewayHttp";

const RUBRIQUES = { renseignementsVises: "R", circonstances: "C", periodeDebut: "2026-11-12T20:00:00.000Z", periodeFin: "2026-11-12T21:00:00.000Z",
  priseConnaissance: "2026-11-12T21:00:00.000Z", personnesConcernees: 3, personnesAuQuebec: 3, mesures: "M" };

describe("IncidentGatewayHttp", () => {
  it("lit et fixe les seuils, lit le registre et une fiche, complète les rubriques et clôt", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/securite/seuils": (corps) => (corps === undefined ? { seuil: 20, fenetreMinutes: 60, estParDefaut: true } : undefined),
      "/api/v1/securite/evenements?page=1&taille=20": () => ({ elements: [], page: 1, totalPages: 0, total: 0 }),
      "/api/v1/securite/evenements/e-1": () => ({ id: "e-1" }),
      "/api/v1/securite/evenements/e-1/rubriques": () => undefined,
      "/api/v1/securite/evenements/e-1/cloture": () => undefined,
    });
    const incident = new IncidentGatewayHttp(http);

    // Act
    const [seuils, , registre, fiche] = await Promise.all([incident.seuils(), incident.definirSeuils(3, 30), incident.lister(1), incident.lire("e-1"),
      incident.completer("e-1", RUBRIQUES), incident.clore("e-1", { causes: "a", actions: "b", mesuresPreventives: "c" })]);

    // Assert
    expect(seuils.seuil).toBe(20);
    expect(registre.total).toBe(0);
    expect(fiche.id).toBe("e-1");
    expect(http.appels.filter((appel) => appel.corps !== undefined).map((appel) => appel.chemin)).toEqual(["/api/v1/securite/seuils",
      "/api/v1/securite/evenements/e-1/rubriques", "/api/v1/securite/evenements/e-1/cloture"]);
  });
});
