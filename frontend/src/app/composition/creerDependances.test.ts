import { describe, expect, it, vi } from "vitest";
import { SessionFactice } from "../../test/SessionFactice";
import { IndexedDbFactice } from "../../test/IndexedDbFactice";
import { PAQUET } from "../../test/donneesSynchronisation";
import { creerDependances } from "./creerDependances";

describe("creerDependances", () => {
  it("branche les ports sur l'API par le transport fourni", async () => {
    // Arrange
    const transport = vi.fn<typeof fetch>().mockResolvedValue(new Response("[]", { status: 200 }));
    const dependances = creerDependances(new SessionFactice({ jeton: "j", locataire: "t", portee: "locataire", permissionsPlateforme: [] }), () => "fr-CA",
      transport);

    // Act
    const types = await dependances.typesIdentifiant.lister();

    // Assert
    expect(types).toEqual([]);
    expect(transport).toHaveBeenCalledWith("/api/v1/referentiels/types-identifiant", expect.anything());
    expect(dependances.organisation).toBeDefined();
    expect(dependances.partenaires).toBeDefined();
    expect(dependances.catalogues).toBeDefined();
    expect(dependances.acces).toBeDefined();
    expect(dependances.connexion).toBeDefined();
    expect(dependances.connexionLocale).toBeDefined();
    expect(dependances.connexionAnnuaire).toBeDefined();
    expect(dependances.secondFacteur).toBeDefined();
    expect(dependances.annuaire).toBeDefined();
    expect(dependances.federation).toBeDefined();
    expect(dependances.licences).toBeDefined();
    expect(dependances.audit).toBeDefined();
    expect(dependances.configuration).toBeDefined();
    expect(dependances.prevision).toBeDefined();
    expect(dependances.menu).toBeDefined();
    expect(dependances.catalogueDenrees).toBeDefined();
    expect(dependances.tarification).toBeDefined();
    expect(dependances.recette).toBeDefined();
    expect(dependances.production).toBeDefined();
    expect(dependances.pilotage).toBeDefined();
    expect(dependances.reprise).toBeDefined();
    expect(dependances.traiteur).toBeDefined();
    expect(dependances.finance).toBeDefined();
  });

  it("sert le fournisseur d'identité sous /oidc de la même origine, royaume et client par défaut (ST-14)", async () => {
    // Arrange
    const reponses = vi.fn<typeof fetch>().mockImplementation(() => Promise.resolve(new Response(JSON.stringify({
      authorization_endpoint: "http://localhost:3000/oidc/realms/vinafood-demo/auth", token_endpoint: "t" }), { status: 200 })));
    vi.stubGlobal("fetch", reponses);
    const dependances = creerDependances(new SessionFactice({ jeton: "j", locataire: "t", portee: "locataire", permissionsPlateforme: [] }),
      () => "fr-CA");

    // Act
    const adresse = new URL(await dependances.fournisseurIdentite.adresseConnexion("/"));

    // Assert
    expect(reponses.mock.calls[0]?.[0]).toBe(`${window.location.origin}/oidc/realms/vinafood-demo/.well-known/openid-configuration`);
    expect(adresse.searchParams.get("client_id")).toBe("vinafood-web");
    expect(adresse.searchParams.get("code_challenge")).toMatch(/^[A-Za-z0-9_-]{43}$/);
    vi.unstubAllGlobals();
  });

  it("prend le royaume et le client de la construction du client (ST-14)", async () => {
    // Arrange
    vi.stubEnv("VITE_OIDC_ROYAUME", "sqo");
    vi.stubEnv("VITE_OIDC_CLIENT", "vinafood-sqo");
    const reponses = vi.fn<typeof fetch>().mockImplementation(() => Promise.resolve(new Response(JSON.stringify({
      authorization_endpoint: "http://localhost:3000/oidc/realms/sqo/auth", token_endpoint: "t" }), { status: 200 })));
    vi.stubGlobal("fetch", reponses);
    const dependances = creerDependances(new SessionFactice({ jeton: "j", locataire: "t", portee: "locataire", permissionsPlateforme: [] }),
      () => "fr-CA");

    // Act
    const adresse = new URL(await dependances.fournisseurIdentite.adresseConnexion("/"));

    // Assert
    expect(reponses.mock.calls[0]?.[0]).toEqual(expect.stringContaining("/oidc/realms/sqo/"));
    expect(adresse.searchParams.get("client_id")).toBe("vinafood-sqo");
    vi.unstubAllGlobals();
    vi.unstubAllEnvs();
  });
});

describe("creerDependances — synchronisation (VF-15)", () => {
  it("compose la file sur l'API, IndexedDB chiffrée par tenant et des clés UUID", async () => {
    // Arrange
    const indexedDb = new IndexedDbFactice();
    vi.stubGlobal("indexedDB", indexedDb.fabrique());
    const transport = vi.fn<typeof fetch>().mockImplementation((adresse) => Promise.resolve(new Response(JSON.stringify(
      (adresse as string).endsWith("/paquet") ? PAQUET : { resultats: [] }), { status: 200 })));
    const { synchronisation } = creerDependances(new SessionFactice({ jeton: "j", locataire: "t", portee: "locataire",
      permissionsPlateforme: [] }), () => "fr-CA", transport);
    await synchronisation.demarrer();
    await synchronisation.telecharger("site-nord");

    // Act
    await synchronisation.saisirCompte({ priseId: "prise-1", denreeId: "farine", quantite: 2, uniteId: "kg", estConfirme: false }, "Farine");

    // Assert
    expect(indexedDb.bases.has("vinafood-synchronisation-t")).toBe(true);
    expect(synchronisation.instantane().operations[0]?.id).toMatch(/^[0-9a-f-]{36}$/);
    expect(synchronisation.maintenant()).toBeInstanceOf(Date);
    vi.unstubAllGlobals();
  });
});
