import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { AUCUN_FILTRE, type SaisieBrouillon } from "../../domaine/modele/Recette";
import { RecetteGatewayHttp } from "./RecetteGatewayHttp";

const ID = "r/1";
const CHEMIN = "/api/v1/recette/recettes/r%2F1";
const VERSION = { numero: 2, etat: "ACTIVE", creeeLe: "a", portionsBase: 10, pertePreparation: 0, perteCuisson: 0, rendement: 100,
  echelle: { portions: 148, facteur: 14.8 } };
const SAISIE: SaisieBrouillon = { portionsBase: "10", portion: "", portionUniteId: "", pertePreparation: "0", perteCuisson: "0",
  modeCuissonId: "", tempsPreparation: "", tempsCuisson: "", temperatureCuisson: "", consigneMaintien: "", temperatureMaintien: "",
  dureeMaintien: "", ingredients: [], etapes: [], ustensiles: [] };

describe("RecetteGatewayHttp", () => {
  it("lit les catalogues de référence", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/recette/references": () => ({ typesPlat: [] }) });

    // Act
    const references = await new RecetteGatewayHttp(http).lireReferences();

    // Assert
    expect(references.typesPlat).toEqual([]);
  });

  it("cherche les denrées proposées", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/recette/denrees?recherche=lait+2": () => [{ id: "d", code: "L", nom: "Lait", unitePrincipaleId: "u" }] });

    // Act
    const denrees = await new RecetteGatewayHttp(http).proposerDenrees("lait 2");

    // Assert
    expect(denrees).toEqual([{ id: "d", code: "L", nom: "Lait", unitePrincipaleId: "u", unites: ["u"] }]);
  });

  it("liste le bottin avec les seuls filtres appliqués", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/recette/recettes?recherche=poulet&etat=ACTIVE&page=1&taille=20": () => ({
      elements: [], page: 1, taille: 20, total: 0, totalPages: 0 }) });

    // Act
    const page = await new RecetteGatewayHttp(http).listerRecettes({ ...AUCUN_FILTRE, recherche: " poulet ", etat: "ACTIVE" }, 1);

    // Assert
    expect(page).toEqual({ elements: [], page: 1, totalPages: 0, total: 0 });
  });

  it("crée une recette et rend son identifiant", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/recette/recettes": () => ({ id: "r-neuve" }) });

    // Act
    const id = await new RecetteGatewayHttp(http).creerRecette({ nom: "Crêpes", typePlatId: "t", portionsBase: "12" });

    // Assert
    expect([id, http.appels[0]?.corps]).toEqual(["r-neuve", { nom: "Crêpes", typePlatId: "t", portionsBase: 12 }]);
  });

  it("lit une recette par son identifiant encodé", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [CHEMIN]: () => ({ id: ID, nom: "P", typePlatId: "t", etat: "ACTIVE", version: 1 }) });

    // Act
    const recette = await new RecetteGatewayHttp(http).lireRecette(ID);

    // Assert
    expect(recette.nom).toBe("P");
  });

  it("modifie la fiche avec la version attendue", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`PUT ${CHEMIN}`]: () => undefined });

    // Act
    await new RecetteGatewayHttp(http).modifierFiche(ID, { nom: "P", typePlatId: "t" }, 4);

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${CHEMIN}`, corps: { nom: "P", typePlatId: "t" }, version: 4 }]);
  });

  it("ouvre une version et rend son numéro", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${CHEMIN}/versions`]: () => ({ numero: 3 }) });

    // Act
    const numero = await new RecetteGatewayHttp(http).ouvrirVersion(ID, 4);

    // Assert
    expect([numero, http.appels[0]?.version]).toEqual([3, 4]);
  });

  it("lit une version mise à l'échelle", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${CHEMIN}/versions/2?portions=148`]: () => VERSION });

    // Act
    const version = await new RecetteGatewayHttp(http).lireVersion(ID, 2, 148, {});

    // Assert
    expect(version.echelle).toEqual({ portions: 148, facteur: 14.8 });
  });

  it("lit la variante d'un gabarit : un paramètre par composante choisie, par rang croissant (EF-02)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${CHEMIN}/versions/2?portions=20&substitution=1%3Ad-tofu&substitution=3%3Ad-dinde`]: () => VERSION });

    // Act
    const version = await new RecetteGatewayHttp(http).lireVersion(ID, 2, 20, { 3: "d-dinde", 1: "d-tofu" });

    // Assert
    expect(version.numero).toBe(2);
  });

  it("lit une version à ses portions de base", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${CHEMIN}/versions/2`]: () => VERSION });

    // Act
    const version = await new RecetteGatewayHttp(http).lireVersion(ID, 2, null, {});

    // Assert
    expect(version.numero).toBe(2);
  });

  it("remplace le brouillon avec la version attendue", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`PUT ${CHEMIN}/brouillon`]: () => undefined });

    // Act
    await new RecetteGatewayHttp(http).modifierBrouillon(ID, SAISIE, 5);

    // Assert
    expect([http.appels[0]?.version, http.appels[0]?.corps]).toEqual([5, expect.objectContaining({ portionsBase: 10, portion: null })]);
  });

  it("active le brouillon avec la version attendue", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${CHEMIN}/brouillon/activation`]: () => undefined });

    // Act
    await new RecetteGatewayHttp(http).activerBrouillon(ID, 6);

    // Assert
    expect(http.appels).toEqual([{ chemin: `${CHEMIN}/brouillon/activation`, corps: undefined, version: 6 }]);
  });

  it("liste les photographies de la recette", async () => {
    // Arrange
    const dto = { id: "p/1", rang: 1, texteRemplacement: "Assiette", typeMedia: "image/png", largeur: 800, hauteur: 600, octets: 9,
      version: 0 };
    const http = new ClientHttpFactice({ [`${CHEMIN}/photos`]: () => [dto] });

    // Act
    const photos = await new RecetteGatewayHttp(http).listerPhotos(ID);

    // Assert
    expect(photos).toEqual([dto]);
  });

  it("lit l'image d'une photographie par son identifiant encodé", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${CHEMIN}/photos/p%2F1/contenu`]: () => "octets" });

    // Act
    const contenu = await new RecetteGatewayHttp(http).lirePhoto(ID, "p/1");

    // Assert
    expect(await contenu.text()).toBe("octets");
  });

  it("dépose le fichier sous son type, le texte de remplacement épuré en paramètre", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`DEPOT ${CHEMIN}/photos?texteRemplacement=Assiette+dress%C3%A9e`]: () => ({ id: "p", rang: 1,
      texteRemplacement: "Assiette dressée", typeMedia: "image/png", largeur: 1, hauteur: 1, octets: 3, version: 0 }) });

    // Act
    const photo = await new RecetteGatewayHttp(http).ajouterPhoto(ID, { fichier: new Blob(["png"], { type: "image/png" }),
      texteRemplacement: "  Assiette dressée " });

    // Assert
    expect([photo.id, http.appels[0]?.corps]).toEqual(["p", { typeMedia: "image/png", texte: "png" }]);
  });

  it("dépose sans paramètre un texte de remplacement vide, que le serveur refuse en nommant le champ", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`DEPOT ${CHEMIN}/photos?`]: () => ({ id: "p", rang: 1, texteRemplacement: "x",
      typeMedia: "image/jpeg", largeur: 1, hauteur: 1, octets: 1, version: 0 }) });

    // Act
    await new RecetteGatewayHttp(http).ajouterPhoto(ID, { fichier: new Blob(["?"]), texteRemplacement: " " });

    // Assert
    expect(http.appels[0]?.corps).toEqual({ typeMedia: "image/jpeg", texte: "?" });
  });

  it("remplace le texte de remplacement sur la version lue", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`PUT ${CHEMIN}/photos/p%2F1`]: () => undefined });

    // Act
    await new RecetteGatewayHttp(http).modifierTextePhoto(ID, "p/1", "Assiette", 3);

    // Assert
    expect(http.appels).toEqual([{ chemin: `PUT ${CHEMIN}/photos/p%2F1`, corps: { texteRemplacement: "Assiette" }, version: 3 }]);
  });

  it("retire une photographie", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`DELETE ${CHEMIN}/photos/p%2F1`]: () => undefined });

    // Act
    await new RecetteGatewayHttp(http).retirerPhoto(ID, "p/1");

    // Assert
    expect(http.appels).toEqual([{ chemin: `DELETE ${CHEMIN}/photos/p%2F1`, corps: undefined }]);
  });
});
