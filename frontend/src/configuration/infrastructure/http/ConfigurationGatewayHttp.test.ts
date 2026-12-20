import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { ConfigurationGatewayHttp } from "./ConfigurationGatewayHttp";

describe("ConfigurationGatewayHttp", () => {
  it("lit la session et le tableau de bord, puis enregistre la composition", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/configuration/session": () => ({ sujet: "moi", permissions: ["approvisionnement.lire"], indicateurs: ["COMMANDES_A_VALIDER"] }),
      "/api/v1/configuration/tableau-de-bord": (corps) => (corps === undefined
        ? { indicateurs: ["COMMANDES_ENVOYEES"], disponibles: ["COMMANDES_ENVOYEES"], estParDefaut: false } : undefined),
    });
    const configuration = new ConfigurationGatewayHttp(http);

    // Act
    const [session, tableau] = await Promise.all([configuration.lireSession(), configuration.lireTableauDeBord(),
      configuration.definirTableauDeBord(["COMMANDES_ENVOYEES", "COMMANDES_A_VALIDER"])]);

    // Assert
    expect(session.indicateurs).toEqual(["COMMANDES_A_VALIDER"]);
    expect(tableau.estParDefaut).toBe(false);
    expect(http.appels.at(-1)?.corps).toEqual({ indicateurs: ["COMMANDES_ENVOYEES", "COMMANDES_A_VALIDER"] });
    expect(tableau.profils).toEqual([]);
    expect(tableau.roles).toEqual([]);
  });

  it("crée, remplace sur la version lue et retire un profil de composition (VF-52)", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/configuration/tableau-de-bord/profils": () => ({ id: "p-1" }),
      "PUT /api/v1/configuration/tableau-de-bord/profils/p%2F1": () => undefined,
      "/api/v1/configuration/tableau-de-bord/profils/p%2F1/retrait": () => undefined,
    });
    const configuration = new ConfigurationGatewayHttp(http);
    const contenu = { nom: "Terrain", priorite: 1, roles: ["r-chef"], indicateurs: ["BUDGET"] };

    // Act
    const [id] = await Promise.all([configuration.creerProfil(contenu), configuration.modifierProfil("p/1", contenu, 3),
      configuration.retirerProfil("p/1")]);

    // Assert
    expect(id).toBe("p-1");
    expect(http.appels).toEqual([{ chemin: "/api/v1/configuration/tableau-de-bord/profils", corps: contenu },
      { chemin: "PUT /api/v1/configuration/tableau-de-bord/profils/p%2F1", corps: contenu, version: 3 },
      { chemin: "/api/v1/configuration/tableau-de-bord/profils/p%2F1/retrait", corps: undefined }]);
  });

  it("crée, rédige et publie un formulaire en n'envoyant que les contraintes saisies", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/configuration/formulaires": (corps) => (corps === undefined ? [] : { id: "f-1" }),
      "/api/v1/configuration/formulaires/f%2F1/brouillon": () => undefined,
      "/api/v1/configuration/formulaires/f%2F1/publication": () => undefined,
      "/api/v1/referentiels/catalogues": () => [{ id: "k", code: "sites", libelles: {} }],
    });
    const configuration = new ConfigurationGatewayHttp(http);
    const champ = { code: "delai", libelle: "Délai", type: "NOMBRE", estObligatoire: false, longueurMaximale: "", minimum: "0", maximum: "neuf",
      catalogueId: "" };

    // Act
    const [formulaires, id, , , , catalogues] = await Promise.all([configuration.listerFormulaires(),
      configuration.creerFormulaire({ code: "", libelleFr: "", champs: [champ] }), configuration.creerFormulaire({ code: "iso", libelleFr: "ISO", champs: [] }), configuration.redigerFormulaire("f/1", [{ ...champ, catalogueId: "k" }]),
      configuration.publierFormulaire("f/1"), configuration.listerCatalogues()]);

    // Assert
    expect(formulaires).toEqual([]);
    expect(id).toBe("f-1");
    expect(catalogues).toEqual([{ id: "k", code: "sites" }]);
    expect(http.appels[1]?.corps).toEqual({ libelles: {}, champs: [{ code: "delai", libelles: { "fr-CA": "Délai" }, type: "NOMBRE",
      estObligatoire: false, minimum: 0, maximum: "neuf" }] });
    expect(http.appels[2]?.corps).toEqual({ code: "iso", libelles: { "fr-CA": "ISO" }, champs: [] });
    expect(http.appels[3]?.corps).toEqual({ champs: [{ code: "delai", libelles: { "fr-CA": "Délai" }, type: "NOMBRE", estObligatoire: false,
      minimum: 0, maximum: "neuf", catalogueId: "k" }] });
  });
  it("lit, liste, définit et retire les compléments d'aide, la clé encodée dans le chemin", async () => {
    // Arrange
    const complement = { cle: "cas", blocs: { "fr-CA": [{ type: "PARAGRAPHE", texte: "Appelez la VinaFoodService." }] } } as const;
    const http = new ClientHttpFactice({
      "/api/v1/configuration/aides": () => [complement],
      "/api/v1/configuration/aides/cas": (corps) => (corps === undefined ? complement : undefined),
      "/api/v1/configuration/aides/a%2Fb/retrait": () => undefined,
    });
    const configuration = new ConfigurationGatewayHttp(http);

    // Act
    const [lu, liste] = await Promise.all([configuration.lireComplementAide("cas"), configuration.listerComplementsAide(),
      configuration.definirComplementAide("cas", complement.blocs), configuration.retirerComplementAide("a/b")]);

    // Assert
    expect(lu).toEqual(complement);
    expect(liste).toEqual([complement]);
    expect(http.appels[2]).toEqual({ chemin: "/api/v1/configuration/aides/cas", corps: { blocs: complement.blocs } });
    expect(http.appels[3]?.chemin).toBe("/api/v1/configuration/aides/a%2Fb/retrait");
  });

  it("répond « aucun complément » à un 404 : l'aide de l'éditeur suffit", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/configuration/aides/cas": () => { throw new ErreurApi(404, "configuration.aide.introuvable"); } });
    const configuration = new ConfigurationGatewayHttp(http);

    // Act
    const lu = await configuration.lireComplementAide("cas");

    // Assert
    expect(lu).toBeNull();
  });

  it("propage toute autre erreur de lecture d'un complément", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/configuration/aides/cas": () => { throw new ErreurApi(500, "commun.erreur"); } });
    const configuration = new ConfigurationGatewayHttp(http);

    // Act & Assert
    await expect(configuration.lireComplementAide("cas")).rejects.toMatchObject({ statut: 500 });
  });
});
