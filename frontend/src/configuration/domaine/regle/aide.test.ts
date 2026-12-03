import { describe, expect, it } from "vitest";
import type { ComplementAide } from "../modele/Aide";
import { blocsAAfficher, cleAide, estLienSur, textesDeListe } from "./aide";

const PARAGRAPHE_FR = { type: "PARAGRAPHE", texte: "Appelez la VinaFoodService." } as const;
const PARAGRAPHE_EN = { type: "PARAGRAPHE", texte: "Call IPC." } as const;

describe("aide (MT-11)", () => {
  it("affiche les blocs de la langue de l'interface quand l'organisation les a traduits", () => {
    // Arrange
    const complement: ComplementAide = { cle: "cas", blocs: { "fr-CA": [PARAGRAPHE_FR], "en-CA": [PARAGRAPHE_EN] } };

    // Act
    const affiches = blocsAAfficher(complement, "en-CA");

    // Assert
    expect(affiches).toEqual({ blocs: [PARAGRAPHE_EN], langue: "en-CA" });
  });

  it.each([
    ["absente", { "fr-CA": [PARAGRAPHE_FR] }],
    ["vide", { "fr-CA": [PARAGRAPHE_FR], "en-CA": [] }],
  ])("revient au fr-CA, attribut lang compris, quand la traduction est %s", (_cas, blocs) => {
    // Arrange
    const complement: ComplementAide = { cle: "cas", blocs };

    // Act
    const affiches = blocsAAfficher(complement, "en-CA");

    // Assert
    expect(affiches).toEqual({ blocs: [PARAGRAPHE_FR], langue: "fr-CA" });
  });

  it("n'affiche aucun bloc si le complément n'a pas de français", () => {
    // Arrange
    const complement: ComplementAide = { cle: "cas", blocs: {} };

    // Act
    const affiches = blocsAAfficher(complement, "en-CA");

    // Assert
    expect(affiches).toEqual({ blocs: [], langue: "fr-CA" });
  });

  it.each([
    ["https://intranet.exemple.ca/vinafood", true],
    ["https://intranet.exemple.ca", true],
    ["/parcours/sejours", true],
    ["/", true],
    ["http://intranet.exemple.ca", false],
    ["javascript:alert(1)", false],
    ["//hote.exemple.ca/chemin", false],
    ["/\\hote.exemple.ca", false],
    ["https://intranet.exemple.ca\\@hote.exemple.ca", false],
    ["https://", false],
    ["https://hote avec espace", false],
    ["/chemin avec espace", false],
    ["parcours/sejours", false],
  ])("juge l'adresse %s sûre : %s", (adresse, attendu) => {
    // Arrange (adresse fournie)

    // Act
    const estSur = estLienSur(adresse);

    // Assert
    expect(estSur).toBe(attendu);
  });

  it.each([
    [{ vue: "sejours" }, "sejours"],
    [{ vue: "patients", aide: "patientsFiche" }, "patientsFiche"],
  ])("prend la clé d'aide de la route, à défaut sa vue (%o)", (reperes, attendue) => {
    // Arrange (repères fournis)

    // Act
    const cle = cleAide(reperes);

    // Assert
    expect(cle).toBe(attendue);
  });

  it.each([
    ["une liste", ["Ouvrez le cas.", 3, "Consignez."], ["Ouvrez le cas.", "Consignez."]],
    ["la clé non traduite", "aide.inconnu.etapes", []],
  ])("ne retient que les textes d'une ressource de liste (%s)", (_cas, valeur, attendus) => {
    // Arrange (ressource fournie)

    // Act
    const textes = textesDeListe(valeur);

    // Assert
    expect(textes).toEqual(attendus);
  });
});
