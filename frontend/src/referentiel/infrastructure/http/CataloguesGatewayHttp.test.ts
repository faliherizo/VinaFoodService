import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { CataloguesGatewayHttp } from "./CataloguesGatewayHttp";

const BASE = "/api/v1/referentiels/catalogues";
const VALEUR = { id: "v", catalogueId: "c/1", code: "SESAME", libelles: { "fr-CA": "SESAME" }, ordre: 0, effetDu: "2020-01-01", estEnVigueur: true,
  estSuspendue: false };
const CORRESPONDANCE = { id: "k", catalogueId: "c/1", systemeSource: "FOURN-A", codeSource: "SES-1", valeurId: "v", codeValeur: "SESAME",
  effetDu: "2020-01-01", estEnVigueur: true };

function page<T>(element: T) {
  return { elements: [element], page: 1, taille: 20, total: 1, totalPages: 1 };
}

function gateway() {
  const http = new ClientHttpFactice({
    [BASE]: (corps?: unknown) => (corps === undefined ? [{ id: "c/1", code: "allergene", libelles: { "fr-CA": "Allergènes" } }]
      : { id: "nouveau" }),
    [`${BASE}/c%2F1/valeurs?page=2&taille=10`]: () => page(VALEUR),
    [`${BASE}/c%2F1/valeurs?enVigueurLe=2026-11-10&taille=100`]: () => ({ ...page(VALEUR),
      elements: [VALEUR, { ...VALEUR, id: "s", estEnVigueur: false, estSuspendue: true }] }),
    [`PUT ${BASE}/c%2F1`]: () => undefined,
    [`${BASE}/c%2F1`]: () => ({ id: "c/1", code: "allergene", libelles: { "fr-CA": "Allergènes alimentaires" }, version: 4 }),
    [`PUT ${BASE}/c%2F1/valeurs/v%2F2`]: () => undefined,
    [`${BASE}/c%2F1/valeurs/v%2F2/suspension`]: () => undefined,
    [`${BASE}/c%2F1/valeurs/v%2F2/reactivation`]: () => undefined,
    [`${BASE}/c%2F1/valeurs`]: () => ({ id: "v-2" }),
    [`${BASE}/c%2F1/valeurs/v%2F2/retrait`]: () => undefined,
    [`${BASE}/c%2F1/correspondances?page=1&taille=10`]: () => page(CORRESPONDANCE),
    [`${BASE}/c%2F1/correspondances`]: () => ({ id: "k-2" }),
  });
  return { http, catalogues: new CataloguesGatewayHttp(http) };
}

describe("CataloguesGatewayHttp", () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ["Date"] });
    vi.setSystemTime(new Date("2026-11-10T15:00:00Z"));
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("lit les catalogues du tenant", async () => {
    // Arrange
    const { catalogues } = gateway();

    // Act
    const liste = await catalogues.listerCatalogues();

    // Assert
    expect(liste).toEqual([{ id: "c/1", code: "allergene", libelles: { "fr-CA": "Allergènes" } }]);
  });

  it("crée un catalogue et renvoie son identifiant", async () => {
    // Arrange
    const { http, catalogues } = gateway();

    // Act
    const id = await catalogues.creerCatalogue({ code: "allergene", libelles: { francais: "Allergènes", anglais: "" } });

    // Assert
    expect(id).toBe("nouveau");
    expect(http.appels).toEqual([{ chemin: BASE, corps: { code: "allergene", libelles: { "fr-CA": "Allergènes" } } }]);
  });

  it("lit une page des valeurs en encodant l'identifiant du catalogue", async () => {
    // Arrange
    const { catalogues } = gateway();

    // Act
    const resultat = await catalogues.listerValeurs("c/1", 2);

    // Assert
    expect(resultat).toEqual({ elements: [{ ...VALEUR, effetAu: null }], page: 1, totalPages: 1 });
  });

  it("modifie les libellés d'un catalogue par un PUT", async () => {
    // Arrange
    const { http, catalogues } = gateway();

    // Act
    await catalogues.modifierCatalogue("c/1", { francais: "Allergènes alimentaires", anglais: "Food allergens" }, 3);

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${BASE}/c%2F1`, corps: { libelles: { "fr-CA": "Allergènes alimentaires", "en-CA": "Food allergens" } },
      version: 3 }]);
  });

  it("relit la version courante d'un catalogue (EF-03)", async () => {
    // Arrange
    const { catalogues } = gateway();

    // Act
    const catalogue = await catalogues.lireCatalogue("c/1");

    // Assert
    expect(catalogue).toEqual({ id: "c/1", code: "allergene", libelles: { "fr-CA": "Allergènes alimentaires" }, version: 4 });
  });

  it("modifie les libellés et l'ordre d'une valeur par un PUT", async () => {
    // Arrange
    const { http, catalogues } = gateway();

    // Act
    await catalogues.modifierValeur("c/1", "v/2", { libelles: { francais: "SESAME", anglais: "" }, ordre: "3" });

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${BASE}/c%2F1/valeurs/v%2F2`, corps: { libelles: { "fr-CA": "SESAME" }, ordre: 3 } }]);
  });

  it.each(["suspension", "reactivation"] as const)("demande la %s d'une valeur", async (changement) => {
    // Arrange
    const { http, catalogues } = gateway();

    // Act
    await catalogues.changerDisponibilite("c/1", "v/2", changement);

    // Assert
    expect(http.appels).toEqual([{ chemin: `${BASE}/c%2F1/valeurs/v%2F2/${changement}`, corps: undefined }]);
  });

  it("lit les valeurs en vigueur aujourd'hui, suspendues exclues", async () => {
    // Arrange
    const { catalogues } = gateway();

    // Act
    const valeurs = await catalogues.listerValeursEnVigueur("c/1");

    // Assert
    expect(valeurs).toEqual([{ ...VALEUR, effetAu: null }]);
  });

  it("ajoute une valeur et renvoie son identifiant", async () => {
    // Arrange
    const { http, catalogues } = gateway();

    // Act
    const id = await catalogues.creerValeur("c/1", { code: "GLUTEN", libelles: { francais: "Gluten", anglais: "Gluten" }, ordre: "", effetDu: "" });

    // Assert
    expect(id).toBe("v-2");
    expect(http.appels).toEqual([{ chemin: `${BASE}/c%2F1/valeurs`, corps: { code: "GLUTEN", libelles: { "fr-CA": "Gluten", "en-CA": "Gluten" } } }]);
  });

  it("retire une valeur à une date", async () => {
    // Arrange
    const { http, catalogues } = gateway();

    // Act
    await catalogues.retirerValeur("c/1", "v/2", "2026-01-01");

    // Assert
    expect(http.appels).toEqual([{ chemin: `${BASE}/c%2F1/valeurs/v%2F2/retrait`, corps: { date: "2026-01-01" } }]);
  });

  it("lit une page des correspondances", async () => {
    // Arrange
    const { catalogues } = gateway();

    // Act
    const resultat = await catalogues.listerCorrespondances("c/1", 1);

    // Assert
    expect(resultat.elements).toEqual([{ ...CORRESPONDANCE, effetAu: null }]);
  });

  it("crée une correspondance et renvoie son identifiant", async () => {
    // Arrange
    const { http, catalogues } = gateway();

    // Act
    const id = await catalogues.creerCorrespondance("c/1", { systemeSource: "FOURN-A", codeSource: "SES-1", valeurId: "v", effetDu: "" });

    // Assert
    expect(id).toBe("k-2");
    expect(http.appels).toEqual([{ chemin: `${BASE}/c%2F1/correspondances`,
      corps: { systemeSource: "FOURN-A", codeSource: "SES-1", valeurId: "v" } }]);
  });
});
