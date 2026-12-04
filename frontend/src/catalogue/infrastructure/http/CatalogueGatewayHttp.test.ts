import { describe, expect, it } from "vitest";
import { AUCUN_FILTRE } from "../../domaine/modele/Denree";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { CatalogueGatewayHttp } from "./CatalogueGatewayHttp";

const KG = { id: "u-kg", code: "KG", libelles: { "fr-CA": "kg" }, estEnVigueur: true };
const RESUME = { id: "d/1", code: "PRO-0001", nom: "Poitrine", categorieId: "c", unitePrincipaleId: "u-kg", nombreFournisseurs: 1,
  estActive: true };
const DENREE = "/api/v1/catalogue/denrees/d%2F1";

function gateway() {
  const http = new ClientHttpFactice({
    "/api/v1/catalogue/references": () => ({ categories: [KG], fournisseurs: [{ id: "f", code: "DN", nom: "Distribution Nord" }] }),
    "/api/v1/catalogue/denrees?page=2&taille=10": () => ({ elements: [RESUME], page: 2, taille: 10, total: 11, totalPages: 2 }),
    "/api/v1/catalogue/denrees?recherche=DN-44120&categorieId=c&allergeneId=a&inclureRetirees=true&page=1&taille=10": () => ({
      elements: [{ ...RESUME, allergenes: [{ allergeneId: "a", presence: "TRACES" }] }], page: 1, taille: 10, total: 1, totalPages: 1 }),
    "/api/v1/catalogue/denrees": () => ({ id: "nouvelle" }),
    [DENREE]: () => ({ ...RESUME, version: 3, valeursNutritives: { base: "PORTION", portion: { valeur: 250, uniteId: "u-ml" },
      reference: "SANTE_CANADA", nutriments: [{ nutriment: "ENERGIE", quantite: 120, unite: "KCAL" }] } }),
    "/api/v1/catalogue/denrees/d%2F2": () => ({ ...RESUME, id: "d/2", version: 0, valeursNutritives: { base: "CENT_GRAMMES",
      reference: "SANTE_CANADA", source: "FCEN" } }),
    "/api/v1/catalogue/denrees/d%2F3": () => ({ ...RESUME, id: "d/3", version: 0, valeursNutritives: null }),
    [`PUT ${DENREE}`]: () => undefined,
    [`PUT ${DENREE}/valeurs-nutritives`]: () => undefined,
    [`PUT ${DENREE}/conversions`]: () => undefined,
    [`${DENREE}/articles`]: () => ({ id: "article" }),
    [`${DENREE}/articles/a%2F1/retrait`]: () => undefined,
    [`${DENREE}/retrait`]: () => undefined,
  });
  return { http, catalogue: new CatalogueGatewayHttp(http) };
}

describe("CatalogueGatewayHttp", () => {
  it("lit les références ; une liste absente devient vide", async () => {
    // Arrange
    const { catalogue } = gateway();

    // Act
    const references = await catalogue.lireReferences();

    // Assert
    expect(references).toEqual({ categories: [KG], unites: [], allergenes: [], fournisseurs: [{ id: "f", code: "DN", nom: "Distribution Nord" }] });
  });

  it("liste une page sans filtre", async () => {
    // Arrange
    const { catalogue } = gateway();

    // Act
    const page = await catalogue.listerDenrees(AUCUN_FILTRE, 2);

    // Assert
    expect(page).toEqual({ elements: [{ ...RESUME, allergenes: [] }], page: 2, totalPages: 2, total: 11 });
  });

  it("envoie chaque filtre posé", async () => {
    // Arrange
    const { catalogue } = gateway();

    // Act
    const page = await catalogue.listerDenrees({ recherche: " DN-44120 ", categorieId: "c", allergeneId: "a", inclureRetirees: true }, 1);

    // Assert
    expect(page.elements[0]?.allergenes).toEqual([{ allergeneId: "a", presence: "TRACES" }]);
  });

  it("crée une denrée ; un choix vide est envoyé null", async () => {
    // Arrange
    const { catalogue, http } = gateway();

    // Act
    const id = await catalogue.creerDenree({ code: "X", nom: "Nom", categorieId: "", unitePrincipaleId: "u-kg" });

    // Assert
    expect(id).toBe("nouvelle");
    expect(http.appels.at(-1)?.corps).toEqual({ code: "X", nom: "Nom", categorieId: null, unitePrincipaleId: "u-kg" });
  });

  it("lit une fiche, ses valeurs nutritives et leurs champs facultatifs", async () => {
    // Arrange
    const { catalogue } = gateway();

    // Act
    const fiches = await Promise.all([catalogue.lireDenree("d/1"), catalogue.lireDenree("d/2"), catalogue.lireDenree("d/3")]);

    // Assert
    expect(fiches[0]).toEqual({ ...RESUME, nombreFournisseurs: undefined, version: 3, allergenes: [], conversions: [], articles: [],
      valeursNutritives: { base: "PORTION", portion: { valeur: 250, uniteId: "u-ml" }, source: null, reference: "SANTE_CANADA",
        nutriments: [{ nutriment: "ENERGIE", quantite: 120, unite: "KCAL", pourcentageValeurQuotidienne: null }] } });
    expect(fiches[1].valeursNutritives).toEqual({ base: "CENT_GRAMMES", portion: null, source: "FCEN", reference: "SANTE_CANADA", nutriments: [] });
    expect(fiches[2].valeursNutritives).toBeNull();
  });

  it("modifie la denrée sur la version lue", async () => {
    // Arrange
    const { catalogue, http } = gateway();

    // Act
    await catalogue.modifierDenree("d/1", { code: "X", nom: "N", categorieId: "", allergenes: [{ allergeneId: "a", presence: "CONTIENT" }] }, 3);

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${DENREE}`, version: 3,
      corps: { code: "X", nom: "N", categorieId: null, allergenes: [{ allergeneId: "a", presence: "CONTIENT" }] } });
  });

  it("définit les valeurs par portion ; un nutriment vide n'est pas déclaré, une virgule devient un point", async () => {
    // Arrange
    const { catalogue, http } = gateway();

    // Act
    await catalogue.definirValeursNutritives("d/1", { base: "PORTION", portionValeur: "250", portionUniteId: "", source: " ",
      nutriments: [{ nutriment: "ENERGIE", quantite: "120,5" }, { nutriment: "SODIUM", quantite: "" }] }, 3);

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${DENREE}/valeurs-nutritives`, version: 3, corps: { base: "PORTION",
      portion: { valeur: 250, uniteId: null }, source: null, nutriments: [{ nutriment: "ENERGIE", quantite: 120.5 }] } });
  });

  it("définit les valeurs par 100 g, sans portion, avec leur source", async () => {
    // Arrange
    const { catalogue, http } = gateway();

    // Act
    await catalogue.definirValeursNutritives("d/1", { base: "CENT_GRAMMES", portionValeur: "", portionUniteId: "", source: "FCEN",
      nutriments: [] }, 3);

    // Assert
    expect(http.appels.at(-1)?.corps).toEqual({ base: "CENT_GRAMMES", portion: null, source: "FCEN", nutriments: [] });
  });

  it("remplace les conversions ; un facteur vide est envoyé null", async () => {
    // Arrange
    const { catalogue, http } = gateway();

    // Act
    await catalogue.definirConversions("d/1", [{ uniteId: "u-ml", facteur: "0.001" }, { uniteId: "", facteur: "" }], 3);

    // Assert
    expect(http.appels.at(-1)).toEqual({ chemin: `PUT ${DENREE}/conversions`, version: 3,
      corps: { conversions: [{ uniteId: "u-ml", facteur: 0.001 }, { uniteId: null, facteur: null }] } });
  });

  it("ajoute un article et retire un article ou la denrée, sur la version lue", async () => {
    // Arrange
    const { catalogue, http } = gateway();

    // Act
    const [id] = await Promise.all([catalogue.ajouterArticle("d/1", { fournisseurId: "f", codeProduit: "DN-1", format: "Caisse",
      uniteCommandeId: "u-cs", facteur: "18" }, 3), catalogue.retirerArticle("d/1", "a/1", 4), catalogue.retirerDenree("d/1", 5)]);

    // Assert
    expect(id).toBe("article");
    expect(http.appels.slice(-3)).toEqual([
      { chemin: `${DENREE}/articles`, version: 3, corps: { fournisseurId: "f", codeProduit: "DN-1", format: "Caisse", uniteCommandeId: "u-cs",
        facteur: 18 } },
      { chemin: `${DENREE}/articles/a%2F1/retrait`, corps: undefined, version: 4 },
      { chemin: `${DENREE}/retrait`, corps: undefined, version: 5 }]);
  });
});
