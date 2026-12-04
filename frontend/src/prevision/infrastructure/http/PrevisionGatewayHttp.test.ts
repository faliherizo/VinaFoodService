import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { PrevisionGatewayHttp } from "./PrevisionGatewayHttp";

const CEDULE = { id: "k", siteId: "s", joursPresents: 14, joursAbsents: 7, premiereArrivee: "2027-01-04" };

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/prevision/contingents": (corps?: unknown) => (corps === undefined
      ? [{ id: "a", nom: "Équipe A", effectif: 120, cedules: [CEDULE] }, { id: "b", nom: "Équipe B", effectif: 40 }]
      : { id: "nouveau" }),
    "/api/v1/prevision/contingents/a%2F1/cedules": () => ({ id: "k-2" }),
    "/api/v1/installations": () => [{ id: "s", code: "CAMP", nom: "Camp", estActive: true, fuseau: "America/Toronto" }],
  });
  return { http, prevision: new PrevisionGatewayHttp(http) };
}

describe("PrevisionGatewayHttp", () => {
  it("lit les contingents ; des cédules absentes deviennent une liste vide", async () => {
    // Arrange
    const { prevision } = gateway();

    // Act
    const contingents = await prevision.listerContingents();

    // Assert
    expect(contingents).toEqual([{ id: "a", nom: "Équipe A", effectif: 120, cedules: [CEDULE] },
      { id: "b", nom: "Équipe B", effectif: 40, cedules: [] }]);
  });

  it("crée un contingent ; un effectif vide est envoyé nul", async () => {
    // Arrange
    const { http, prevision } = gateway();

    // Act
    const id = await prevision.creerContingent({ nom: "Équipe C", effectif: " " });

    // Assert
    expect(id).toBe("nouveau");
    expect(http.appels).toEqual([{ chemin: "/api/v1/prevision/contingents", corps: { nom: "Équipe C", effectif: null } }]);
  });

  it("ajoute une cédule au contingent, nombres convertis sans troncature", async () => {
    // Arrange
    const { http, prevision } = gateway();

    // Act
    const id = await prevision.ajouterCedule("a/1", { siteId: "s", joursPresents: "14", joursAbsents: "0.5", premiereArrivee: "2027-01-04" });

    // Assert
    expect(id).toBe("k-2");
    expect(http.appels[0]?.corps).toEqual({ siteId: "s", joursPresents: 14, joursAbsents: 0.5, premiereArrivee: "2027-01-04" });
  });

  it("envoie nuls un site et une date vides", async () => {
    // Arrange
    const { http, prevision } = gateway();

    // Act
    await prevision.ajouterCedule("a/1", { siteId: "", joursPresents: "", joursAbsents: "7", premiereArrivee: "" });

    // Assert
    expect(http.appels[0]?.corps).toEqual({ siteId: null, joursPresents: null, joursAbsents: 7, premiereArrivee: null });
  });

  it("lit les sites et leur état d'activité", async () => {
    // Arrange
    const { prevision } = gateway();

    // Act
    const sites = await prevision.listerSites();

    // Assert
    expect(sites).toEqual([{ id: "s", code: "CAMP", nom: "Camp", estActif: true }]);
  });
});
