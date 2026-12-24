import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { SaisieBrouillon } from "../../domaine/modele/Recette";
import type { VersionRecetteDto } from "../dto/RecetteDto";
import {
  versDemandeBrouillon, versDemandeFiche, versDemandeRecette, versDenreeProposee, versNombre, versPage, versRecette, versReferences,
  versParametresSubstitution, versResume, versVersion,
} from "./mappeurRecette";

const SAISIE: SaisieBrouillon = {
  portionsBase: "10", portion: "0,25", portionUniteId: "u-kg", pertePreparation: "5", perteCuisson: "10", modeCuissonId: "c-four",
  tempsPreparation: "", tempsCuisson: "35", temperatureCuisson: "180", consigneMaintien: "Garder chaud", temperatureMaintien: "60",
  dureeMaintien: "120", ingredients: [{ denreeId: "d-poulet", quantite: "1,5", uniteId: "u-kg", precision: "", substituts: [] }],
  etapes: ["Saisir"], ustensiles: [{ ustensileId: "us-louche", nombre: "1" }],
};

const VERSION_DTO: VersionRecetteDto = {
  numero: 2, etat: "ACTIVE", creeeLe: "2026-11-01T15:00:00Z", portionsBase: 10, pertePreparation: 5, perteCuisson: 10, rendement: 85.5,
  echelle: { portions: 148, facteur: 14.8 },
  ingredients: [
    { rang: 2, denreeId: "d-lait", code: "LAIT", nom: "Lait", quantite: 500, uniteId: "u-ml", quantiteAProduire: 7400,
      enUnitePrincipale: { valeur: 7.4, uniteId: "u-l" }, conversionAbsente: false, precision: "2 %" },
    { rang: 1, denreeId: "d-poulet", code: "POULET", nom: "Poulet", quantite: 1.5, uniteId: "u-kg", quantiteAProduire: 22.2 },
  ],
  allergenes: [{ allergeneId: "a-lait", presence: "CONTIENT", denrees: ["Lait"] }, { allergeneId: "a-ble", presence: "TRACES" }],
};

describe("mappeur des lectures", () => {
  it("lit les catalogues de référence, absents compris", () => {
    // Act
    const references = versReferences({ typesPlat: [{ id: "t", code: "C", libelles: null, estEnVigueur: true }], unites: null });

    // Assert
    expect(references).toEqual({ typesPlat: [{ id: "t", code: "C", libelles: {}, estEnVigueur: true }], modesCuisson: [], ustensiles: [],
      unites: [], allergenes: [], categories: [] });
  });

  it("propose l'unité principale seule à une denrée sans conversion connue", () => {
    // Act
    const denrees = [versDenreeProposee({ id: "d", code: "D", nom: "D", unitePrincipaleId: "u-kg" }),
      versDenreeProposee({ id: "d", code: "D", nom: "D", unitePrincipaleId: "u-kg", unites: ["u-kg", "u-g"] })];

    // Assert
    expect(denrees.map((denree) => denree.unites)).toEqual([["u-kg"], ["u-kg", "u-g"]]);
  });

  it("lit une page du bottin", () => {
    // Arrange
    const dto = { elements: [{ id: "r", nom: "Crêpes", typePlatId: "t", etat: "BROUILLON" as const, portionsBase: 12 }], page: 0, taille: 20,
      total: 1, totalPages: 1 };

    // Act
    const page = versPage(dto, versResume);

    // Assert
    expect(page).toEqual({ elements: [{ id: "r", nom: "Crêpes", typePlatId: "t", etat: "BROUILLON", versionActive: null,
      versionBrouillon: null, portionsBase: 12, estGabarit: false, allergenes: [] }], page: 0, totalPages: 1, total: 1 });
  });

  it("lit les allergènes d'une ligne du bottin", () => {
    // Act
    const resume = versResume({ id: "r", nom: "P", typePlatId: "t", etat: "ACTIVE", versionActive: 2, versionBrouillon: null, portionsBase: 10,
      estGabarit: true, allergenes: [{ allergeneId: "a", presence: "CONTIENT" }] });

    // Assert
    expect([resume.versionActive, resume.estGabarit, resume.allergenes]).toEqual([2, true, [{ allergeneId: "a", presence: "CONTIENT" }]]);
  });

  it("lit une recette, versions triées", () => {
    // Act
    const recette = versRecette({ id: "r", nom: "P", typePlatId: "t", etat: "PROPOSEE", versionActive: 1, versionBrouillon: 2, version: 3,
      versions: [{ numero: 2, etat: "BROUILLON", creeeLe: "b" }, { numero: 1, etat: "ACTIVE", creeeLe: "a", activeeLe: "c" }] });

    // Assert
    expect(recette.versions).toEqual([{ numero: 1, etat: "ACTIVE", creeeLe: "a", activeeLe: "c", remplaceeLe: null },
      { numero: 2, etat: "BROUILLON", creeeLe: "b", activeeLe: null, remplaceeLe: null }]);
  });

  it("lit une recette sans version", () => {
    // Act
    const recette = versRecette({ id: "r", nom: "P", typePlatId: "t", etat: "BROUILLON", version: 0 });

    // Assert
    expect([recette.versionActive, recette.versionBrouillon, recette.versions]).toEqual([null, null, []]);
  });

  it("lit une version mise à l'échelle, ingrédients dans l'ordre", () => {
    // Act
    const version = versVersion(VERSION_DTO);

    // Assert
    expect([version.ingredients.map((ingredient) => [ingredient.nom, ingredient.precision, ingredient.enUnitePrincipale, ingredient.conversionAbsente]),
      version.allergenes, version.echelle]).toEqual([
      [["Poulet", null, null, false], ["Lait", "2 %", { valeur: 7.4, uniteId: "u-l" }, false]],
      [{ allergeneId: "a-lait", presence: "CONTIENT", denrees: ["Lait"] }, { allergeneId: "a-ble", presence: "TRACES", denrees: [] }],
      { portions: 148, facteur: 14.8 }]);
  });

  it("lit les champs facultatifs absents d'une version comme absents", () => {
    // Act
    const version = versVersion({ ...VERSION_DTO, ingredients: null, allergenes: null });

    // Assert
    expect([version.portion, version.modeCuissonId, version.tempsPreparation, version.consigneMaintien, version.dureeMaintien,
      version.ingredients, version.etapes, version.ustensiles, version.allergenes]).toEqual([null, null, null, null, null, [], [], [], []]);
  });

  it("lit les champs facultatifs présents d'une version", () => {
    // Act
    const version = versVersion({ ...VERSION_DTO, portion: { valeur: 0.25, uniteId: "u-kg" }, modeCuissonId: "c", tempsPreparation: 20,
      tempsCuisson: 35, temperatureCuisson: 180, consigneMaintien: "Chaud", temperatureMaintien: 60, dureeMaintien: 120, etapes: ["A"],
      ustensiles: [{ ustensileId: "us", nombre: 1 }] });

    // Assert
    expect([version.portion, version.tempsCuisson, version.temperatureMaintien, version.etapes, version.ustensiles]).toEqual([
      { valeur: 0.25, uniteId: "u-kg" }, 35, 60, ["A"], [{ ustensileId: "us", nombre: 1 }]]);
  });
});

describe("mappeur des gabarits (EF-02)", () => {
  it("lit les composantes d'une ligne substituable, leur catégorie et la pastille de gabarit", () => {
    // Arrange
    const ingredient = { rang: 1, denreeId: "d-tofu", code: "TOFU", nom: "Tofu", categorieId: "c-pro", quantite: 1.2, uniteId: "u-kg",
      quantiteAProduire: 1.2, composantes: [
        { denreeId: "d-poulet", code: "POULET", nom: "Poulet", quantite: 1.5, uniteId: "u-kg", estPrevue: true, estRetenue: false },
        { denreeId: "d-tofu", code: "TOFU", nom: "Tofu", quantite: 1.2, uniteId: "u-kg", allergenes: [{ allergeneId: "a-soja", presence: "CONTIENT" as const }],
          estPrevue: false, estRetenue: true }] };

    // Act
    const version = versVersion({ ...VERSION_DTO, estGabarit: true, ingredients: [ingredient] });

    // Assert
    expect(version.estGabarit).toBe(true);
    expect(version.ingredients[0]?.categorieId).toBe("c-pro");
    expect(version.ingredients[0]?.composantes).toEqual([
      { denreeId: "d-poulet", code: "POULET", nom: "Poulet", quantite: { valeur: 1.5, uniteId: "u-kg" }, allergenes: [], estPrevue: true,
        estRetenue: false },
      { denreeId: "d-tofu", code: "TOFU", nom: "Tofu", quantite: { valeur: 1.2, uniteId: "u-kg" },
        allergenes: [{ allergeneId: "a-soja", presence: "CONTIENT" }], estPrevue: false, estRetenue: true }]);
  });

  it("lit une composante dont la denrée a quitté le catalogue, et une ligne fixe sans composante", () => {
    // Arrange
    const composante = { denreeId: "d-x", code: null, nom: null, quantite: 1, uniteId: "u-kg", estPrevue: false, estRetenue: false };
    const fixe = { rang: 2, denreeId: "d", code: "D", nom: "D", quantite: 1, uniteId: "u-kg", quantiteAProduire: 1 };

    // Act
    const version = versVersion({ ...VERSION_DTO, ingredients: [{ ...fixe, rang: 1, composantes: [composante] }, fixe] });

    // Assert
    expect(version.estGabarit).toBe(false);
    expect(version.ingredients.map((ligne) => [ligne.categorieId, ligne.composantes.map((choix) => [choix.code, choix.nom])]))
      .toEqual([[null, [[null, null]]], [null, []]]);
  });

  it("écrit les choix de composante par rang croissant", () => {
    // Act
    const parametres = versParametresSubstitution({ 12: "d-b", 2: "d-a" });

    // Assert
    expect(parametres).toEqual(["2:d-a", "12:d-b"]);
  });

  it("envoie les substituts d'un ingrédient, un champ vide comme nul", () => {
    // Arrange
    const ingredients = [{ denreeId: "d-poulet", quantite: "1,5", uniteId: "u-kg", precision: "",
      substituts: [{ denreeId: "d-tofu", quantite: "1,2", uniteId: "u-kg" }, { denreeId: "", quantite: "", uniteId: "" }] }];

    // Act
    const demande = versDemandeBrouillon({ ...SAISIE, ingredients });

    // Assert
    expect(demande).toMatchObject({ ingredients: [{ substituts: [{ denreeId: "d-tofu", quantite: 1.2, uniteId: "u-kg" },
      { denreeId: null, quantite: null, uniteId: null }] }] });
  });

  it("refuse la quantité illisible d'un substitut en nommant la liste des ingrédients", async () => {
    // Arrange
    const ingredients = [{ denreeId: "d", quantite: "1", uniteId: "u", precision: "", substituts: [{ denreeId: "t", quantite: "1,2 kg", uniteId: "u" }] }];

    // Act
    const refus = await Promise.resolve().then(() => versDemandeBrouillon({ ...SAISIE, ingredients })).catch((erreur: unknown) => erreur);

    // Assert
    expect(refus).toEqual(new ErreurApi(400, "commun.validation.invalide", [{ champ: "ingredients", code: "commun.validation.format-invalide" }]));
  });
});

describe("mappeur des écritures", () => {
  it.each([["1,5", 1.5], [" 2 ", 2], ["", null], ["abc", null]])("lit le nombre « %s »", (saisie, attendu) => {
    // Act
    const nombre = versNombre(saisie);

    // Assert
    expect(nombre).toBe(attendu);
  });

  it("demande la création d'une recette, type absent envoyé nul", () => {
    // Act
    const demande = versDemandeRecette({ nom: "Crêpes", typePlatId: " ", portionsBase: "12" });

    // Assert
    expect(demande).toEqual({ nom: "Crêpes", typePlatId: null, portionsBase: 12 });
  });

  it("demande la modification de la fiche", () => {
    // Act
    const demande = versDemandeFiche({ nom: "Crêpes", typePlatId: "t" });

    // Assert
    expect(demande).toEqual({ nom: "Crêpes", typePlatId: "t" });
  });

  it("demande le remplacement du brouillon", () => {
    // Act
    const demande = versDemandeBrouillon(SAISIE);

    // Assert
    expect(demande).toEqual({ portionsBase: 10, portion: { valeur: 0.25, uniteId: "u-kg" }, pertePreparation: 5, perteCuisson: 10,
      modeCuissonId: "c-four", tempsPreparation: null, tempsCuisson: 35, temperatureCuisson: 180, consigneMaintien: "Garder chaud",
      temperatureMaintien: 60, dureeMaintien: 120,
      ingredients: [{ denreeId: "d-poulet", quantite: 1.5, uniteId: "u-kg", precision: null, substituts: [] }], etapes: ["Saisir"],
      ustensiles: [{ ustensileId: "us-louche", nombre: 1 }] });
  });

  it("envoie une portion absente comme nulle, et des champs vides comme nuls", () => {
    // Act
    const demande = versDemandeBrouillon({ ...SAISIE, portion: " ", portionUniteId: "", modeCuissonId: "", consigneMaintien: "",
      ingredients: [{ denreeId: "", quantite: "", uniteId: "", precision: "fin", substituts: [] }], ustensiles: [{ ustensileId: "", nombre: "" }] });

    // Assert
    expect(demande).toMatchObject({ portion: null, modeCuissonId: null, consigneMaintien: null,
      ingredients: [{ denreeId: null, quantite: null, uniteId: null, precision: "fin" }], ustensiles: [{ ustensileId: null, nombre: null }] });
  });

  it("envoie une portion partielle pour que le serveur nomme ce qui manque", () => {
    // Act
    const demande = versDemandeBrouillon({ ...SAISIE, portion: "", portionUniteId: "u-kg" });

    // Assert
    expect(demande).toMatchObject({ portion: { valeur: null, uniteId: "u-kg" } });
  });

  it("refuse un nombre illisible en nommant chaque champ une seule fois", async () => {
    // Arrange
    const saisie = { ...SAISIE, portion: "un quart", tempsCuisson: "35 min",
      ingredients: [{ denreeId: "d", quantite: "1,5 kg", uniteId: "u", precision: "", substituts: [] }, { denreeId: "d", quantite: "x", uniteId: "u", precision: "", substituts: [] }] };

    // Act
    const refus = await Promise.resolve().then(() => versDemandeBrouillon(saisie)).catch((erreur: unknown) => erreur);

    // Assert
    expect(refus).toEqual(new ErreurApi(400, "commun.validation.invalide", [{ champ: "portion", code: "commun.validation.format-invalide" },
      { champ: "tempsCuisson", code: "commun.validation.format-invalide" }, { champ: "ingredients", code: "commun.validation.format-invalide" }]));
  });
});
