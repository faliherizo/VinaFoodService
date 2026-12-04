import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { OrganisationGatewayHttp } from "./OrganisationGatewayHttp";

const LIEU = { id: "l", installationId: "i/1", code: "FROID", nom: "Chambre froide", typeId: "t-froid" };
const REGION = { id: "r", code: "NORD", nom: "Nord" };
const TYPE = { id: "t", code: "CAMP", libelles: { "fr-CA": "Camp" }, estEnVigueur: true };

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/installations": (corps?: unknown) => (corps === undefined
      ? [{ id: "i", code: "CAMP-NORD", nom: "Camp Nord", activeDu: "2020-01-01", estActive: true, fuseau: "America/Toronto" }]
      : { id: "nouvelle" }),
    "/api/v1/installations/parametres": (corps?: unknown) => (corps === undefined
      ? { catalogues: [{ id: "k", code: "natures", libelles: { "fr-CA": "Natures" } }] } : undefined),
    "/api/v1/installations/types": () => [TYPE],
    "/api/v1/installations/types-lieux": () => [{ ...TYPE, id: "t-froid", code: "REFRIGERE" }],
    "/api/v1/installations/i%2F1/fermeture": () => undefined,
    "/api/v1/installations/i%2F1": () => ({ id: "i/1", code: "CAMP-NORD", nom: "Camp Nord", activeDu: "2020-01-01", estActive: true,
      fuseau: "America/Toronto", version: 4 }),
    "PUT /api/v1/installations/i%2F1": () => undefined,
    "/api/v1/installations/i%2F1/lieux-stockage": (corps?: unknown) => (corps === undefined ? [LIEU] : { id: "l-2" }),
    "/api/v1/regions": (corps?: unknown) => (corps === undefined ? [REGION] : { id: "r-2" }),
  });
  return { http, organisation: new OrganisationGatewayHttp(http) };
}

describe("OrganisationGatewayHttp", () => {
  it("lit les sites du tenant", async () => {
    // Arrange
    const { organisation } = gateway();

    // Act
    const installations = await organisation.listerInstallations();

    // Assert
    expect(installations).toEqual([{ id: "i", code: "CAMP-NORD", nom: "Camp Nord", activeDu: "2020-01-01", activeAu: null, estActive: true,
      typeId: null, regionId: null, fuseau: "America/Toronto", capacite: null }]);
  });

  it("crée un site et renvoie son identifiant", async () => {
    // Arrange
    const { http, organisation } = gateway();

    // Act
    const id = await organisation.creerInstallation({ code: "CAMP-NORD", nom: "Camp Nord", activeDu: "", typeId: "", regionId: "r",
      fuseau: "", capacite: "240" });

    // Assert
    expect(id).toBe("nouvelle");
    expect(http.appels).toEqual([{ chemin: "/api/v1/installations", corps: { code: "CAMP-NORD", nom: "Camp Nord", regionId: "r", capacite: 240 } }]);
  });

  it("lit les types de site et les types de lieu des catalogues désignés", async () => {
    // Arrange
    const { organisation } = gateway();

    // Act
    const [site, lieu] = await Promise.all([organisation.listerTypes(), organisation.listerTypesLieux()]);

    // Assert
    expect(site).toEqual([TYPE]);
    expect(lieu).toEqual([{ ...TYPE, id: "t-froid", code: "REFRIGERE" }]);
  });

  it("lit les paramètres sans catalogue désigné", async () => {
    // Arrange
    const { organisation } = gateway();

    // Act
    const parametres = await organisation.lireParametres();

    // Assert
    expect(parametres).toEqual({ catalogueTypesInstallationId: null, catalogueTypesLieuxId: null,
      catalogues: [{ id: "k", code: "natures", libelles: { "fr-CA": "Natures" } }] });
  });

  it("désigne les deux catalogues puis retire les désignations", async () => {
    // Arrange
    const { http, organisation } = gateway();
    await organisation.designerCatalogues({ typesSite: "k", typesLieux: "l" });

    // Act
    await organisation.designerCatalogues({ typesSite: "", typesLieux: "" });

    // Assert
    expect(http.appels).toEqual([
      { chemin: "/api/v1/installations/parametres", corps: { catalogueTypesInstallationId: "k", catalogueTypesLieuxId: "l" } },
      { chemin: "/api/v1/installations/parametres", corps: { catalogueTypesInstallationId: null, catalogueTypesLieuxId: null } },
    ]);
  });

  it("ferme un site en encodant son identifiant dans le chemin", async () => {
    // Arrange
    const { http, organisation } = gateway();

    // Act
    await organisation.fermerInstallation("i/1", "2027-01-01");

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/installations/i%2F1/fermeture", corps: { date: "2027-01-01" } }]);
  });

  it("lit un site et sa version", async () => {
    // Arrange
    const { organisation } = gateway();

    // Act
    const installation = await organisation.lireInstallation("i/1");

    // Assert
    expect(installation).toMatchObject({ id: "i/1", nom: "Camp Nord", version: 4, capacite: null });
  });

  it("remplace le réglage d'un site sur la version lue, sans région ni capacité vides", async () => {
    // Arrange
    const { http, organisation } = gateway();

    // Act
    await organisation.modifierInstallation("i/1", { nom: "Camp Nord II", fuseau: "America/Toronto", regionId: "", capacite: " " }, 4);

    // Assert
    expect(http.appels).toEqual([{ chemin: "PUT /api/v1/installations/i%2F1",
      corps: { nom: "Camp Nord II", fuseau: "America/Toronto" }, version: 4 }]);
  });

  it("lit les lieux de stockage d'un site", async () => {
    // Arrange
    const { organisation } = gateway();

    // Act
    const lieux = await organisation.listerLieuxStockage("i/1");

    // Assert
    expect(lieux).toEqual([LIEU]);
  });

  it("ouvre un lieu de stockage typé et renvoie son identifiant", async () => {
    // Arrange
    const { http, organisation } = gateway();

    // Act
    const id = await organisation.ouvrirLieuStockage("i/1", { code: "FROID", nom: "Chambre froide", typeId: "t-froid" });

    // Assert
    expect(id).toBe("l-2");
    expect(http.appels).toEqual([{ chemin: "/api/v1/installations/i%2F1/lieux-stockage",
      corps: { code: "FROID", nom: "Chambre froide", typeId: "t-froid" } }]);
  });

  it("lit les régions et en crée une", async () => {
    // Arrange
    const { http, organisation } = gateway();
    const regions = await organisation.listerRegions();

    // Act
    const id = await organisation.creerRegion({ code: "SUD", nom: "Sud" });

    // Assert
    expect(regions).toEqual([REGION]);
    expect(id).toBe("r-2");
    expect(http.appels).toContainEqual({ chemin: "/api/v1/regions", corps: { code: "SUD", nom: "Sud" } });
  });
});
