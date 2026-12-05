import { describe, expect, it } from "vitest";
import type { LigneIngredient, VersionRecette } from "../modele/Recette";
import {
  champsInitiaux, champsLus, choisirDenree, deplacer, ligneIngredientVide, ligneSubstitutVide, ligneUstensileVide, lignesEtapes, lignesIngredients,
  lignesUstensiles, nombreSaisi, NOMS_CHAMPS_SIMPLES, remplacer, retirer, saisieIngredients, saisieUstensiles,
} from "./lignesBrouillon";

const VERSION: VersionRecette = {
  numero: 2, etat: "BROUILLON", creeeLe: "2026-11-01T15:00:00Z", activeeLe: null, remplaceeLe: null, portionsBase: 10,
  portion: { valeur: 0.25, uniteId: "u-kg" }, pertePreparation: 5, perteCuisson: 10, rendement: 85.5, modeCuissonId: "c-four",
  tempsPreparation: 20, tempsCuisson: 35, temperatureCuisson: 180, consigneMaintien: "Garder chaud", temperatureMaintien: 60,
  dureeMaintien: 120, echelle: { portions: 10, facteur: 1 }, estGabarit: false,
  ingredients: [{ rang: 1, denreeId: "d-poulet", code: "POULET", nom: "Poulet", categorieId: null, quantite: 1.5, uniteId: "u-kg",
    precision: null, quantiteAProduire: 1.5, enUnitePrincipale: null, conversionAbsente: false, composantes: [] }],
  etapes: ["Saisir", "Cuire"], ustensiles: [{ ustensileId: "us-louche", nombre: 1 }], allergenes: [],
};

const VIDE: VersionRecette = { ...VERSION, portion: null, modeCuissonId: null, tempsPreparation: null, tempsCuisson: null,
  temperatureCuisson: null, consigneMaintien: null, temperatureMaintien: null, dureeMaintien: null };

function compteur(): () => string {
  let rang = 0;
  return () => `c${String(++rang)}`;
}

describe("déplacement des lignes", () => {
  it("échange une ligne avec sa voisine", () => {
    // Act
    const lignes = deplacer(["a", "b", "c"], 1, -1);

    // Assert
    expect(lignes).toEqual(["b", "a", "c"]);
  });

  it("ne change rien hors des bornes", () => {
    // Arrange
    const lignes = ["a", "b"];

    // Act
    const resultat = deplacer(lignes, 1, 1);

    // Assert
    expect(resultat).toBe(lignes);
  });

  it("remplace et retire une ligne par son rang", () => {
    // Act
    const resultats = [remplacer(["a", "b"], 1, "x"), retirer(["a", "b", "c"], 0)];

    // Assert
    expect(resultats).toEqual([["a", "x"], ["b", "c"]]);
  });
});

describe("choisirDenree", () => {
  const DENREE = { id: "d-lait", code: "LAIT", nom: "Lait 2 %", unitePrincipaleId: "u-l", unites: ["u-l", "u-ml"] };

  it("garde l'unité saisie si la denrée sait la convertir", () => {
    // Arrange
    const ligne: LigneIngredient = { ...ligneIngredientVide("c1"), uniteId: "u-ml" };

    // Act
    const choisie = choisirDenree(ligne, DENREE);

    // Assert
    expect(choisie).toEqual({ ...ligne, denree: { id: "d-lait", code: "LAIT", nom: "Lait 2 %" }, unites: ["u-l", "u-ml"], uniteId: "u-ml" });
  });

  it("prend l'unité principale sinon", () => {
    // Act
    const choisie = choisirDenree({ ...ligneIngredientVide("c1"), uniteId: "u-kg" }, DENREE);

    // Assert
    expect(choisie.uniteId).toBe("u-l");
  });
});

describe("nombreSaisi", () => {
  it.each([[null, "fr-CA", ""], [0.25, "fr-CA", "0,25"], [0.25, "en-CA", "0.25"]])("%s en %s : « %s »", (valeur, langue, attendu) => {
    // Act
    const texte = nombreSaisi(valeur, langue);

    // Assert
    expect(texte).toBe(attendu);
  });
});

describe("lignes reprises de la version", () => {
  it("reprend les ingrédients, sans unités connues", () => {
    // Act
    const lignes = lignesIngredients(VERSION, "fr-CA", compteur());

    // Assert
    expect(lignes).toEqual([{ cle: "c1", denree: { id: "d-poulet", code: "POULET", nom: "Poulet" }, unites: null, quantite: "1,5",
      uniteId: "u-kg", precision: "", substituts: [] }]);
  });

  it("reprend une précision saisie", () => {
    // Arrange
    const version = { ...VERSION, ingredients: VERSION.ingredients.map((ingredient) => ({ ...ingredient, precision: "en dés" })) };

    // Act
    const lignes = lignesIngredients(version, "en-CA", compteur());

    // Assert
    expect(lignes.map((ligne) => [ligne.quantite, ligne.precision])).toEqual([["1.5", "en dés"]]);
  });

  it("reprend les étapes et les ustensiles", () => {
    // Arrange
    const cle = compteur();

    // Act
    const lignes = [lignesEtapes(VERSION, cle), lignesUstensiles(VERSION, cle)];

    // Assert
    expect(lignes).toEqual([[{ cle: "c1", texte: "Saisir" }, { cle: "c2", texte: "Cuire" }], [{ cle: "c3", ustensileId: "us-louche", nombre: "1" }]]);
  });

  it("crée des lignes vides", () => {
    // Act
    const lignes = [ligneIngredientVide("a"), ligneUstensileVide("b")];

    // Assert
    expect(lignes).toEqual([{ cle: "a", denree: null, unites: null, quantite: "", uniteId: "", precision: "", substituts: [] },
      { cle: "b", ustensileId: "", nombre: "1" }]);
  });
});

describe("champs simples", () => {
  it("préremplit les champs depuis la version lue", () => {
    // Act
    const champs = champsInitiaux(VERSION, "fr-CA");

    // Assert
    expect(champs).toEqual({ portionsBase: "10", portion: "0,25", portionUniteId: "u-kg", pertePreparation: "5", perteCuisson: "10",
      modeCuissonId: "c-four", tempsPreparation: "20", tempsCuisson: "35", temperatureCuisson: "180", consigneMaintien: "Garder chaud",
      temperatureMaintien: "60", dureeMaintien: "120" });
  });

  it("laisse vides les champs facultatifs absents", () => {
    // Act
    const champs = champsInitiaux(VIDE, "fr-CA");

    // Assert
    expect([champs.portion, champs.portionUniteId, champs.modeCuissonId, champs.consigneMaintien, champs.dureeMaintien]).toEqual(["", "", "", "", ""]);
  });

  it("lit chaque champ simple du formulaire par son nom", () => {
    // Act
    const champs = champsLus((nom) => `<${nom}>`);

    // Assert
    expect(Object.keys(champs)).toEqual([...NOMS_CHAMPS_SIMPLES]);
  });
});

describe("saisie des listes", () => {
  it("envoie l'identifiant de la denrée, vide si aucune n'est choisie", () => {
    // Arrange
    const lignes = [{ ...ligneIngredientVide("a"), quantite: "2" }, choisirDenree(ligneIngredientVide("b"),
      { id: "d", code: "D", nom: "D", unitePrincipaleId: "u", unites: ["u"] })];

    // Act
    const saisie = saisieIngredients(lignes);

    // Assert
    expect(saisie).toEqual([{ denreeId: "", quantite: "2", uniteId: "", precision: "", substituts: [] },
      { denreeId: "d", quantite: "", uniteId: "u", precision: "", substituts: [] }]);
  });

  it("envoie les ustensiles saisis", () => {
    // Act
    const saisie = saisieUstensiles([{ cle: "a", ustensileId: "us", nombre: "2" }]);

    // Assert
    expect(saisie).toEqual([{ ustensileId: "us", nombre: "2" }]);
  });
});

describe("substituts d'une composante (EF-02)", () => {
  const DENREE = { id: "d-lait", code: "LAIT", nom: "Lait 2 %", unitePrincipaleId: "u-l", unites: ["u-l", "u-ml"] };
  const COMPOSANTES = [
    { denreeId: "d-poulet", code: "POULET", nom: "Poulet", quantite: { valeur: 1.5, uniteId: "u-kg" }, allergenes: [], estPrevue: true,
      estRetenue: true },
    { denreeId: "d-tofu", code: "TOFU", nom: "Tofu", quantite: { valeur: 1.2, uniteId: "u-kg" }, allergenes: [], estPrevue: false,
      estRetenue: false },
    { denreeId: "d-x", code: null, nom: null, quantite: { valeur: 2, uniteId: "u-kg" }, allergenes: [], estPrevue: false, estRetenue: false },
  ];

  it("reprend les substituts lus, sans la denrée prévue, avec leur quantité de base", () => {
    // Arrange
    const gabarit = { ...VERSION, ingredients: VERSION.ingredients.map((ligne) => ({ ...ligne, composantes: COMPOSANTES })) };
    let numero = 0;

    // Act
    const lignes = lignesIngredients(gabarit, "fr-CA", () => `c${String(++numero)}`);

    // Assert
    expect(lignes[0]?.substituts).toEqual([
      { cle: "c2", denree: { id: "d-tofu", code: "TOFU", nom: "Tofu" }, unites: null, quantite: "1,2", uniteId: "u-kg" },
      { cle: "c3", denree: { id: "d-x", code: "", nom: "" }, unites: null, quantite: "2", uniteId: "u-kg" }]);
  });

  it("garde l'unité d'un substitut si sa denrée la convertit", () => {
    // Act
    const choisi = choisirDenree({ ...ligneSubstitutVide("s1"), uniteId: "u-ml" }, DENREE);

    // Assert
    expect(choisi).toEqual({ cle: "s1", denree: { id: "d-lait", code: "LAIT", nom: "Lait 2 %" }, unites: ["u-l", "u-ml"], quantite: "",
      uniteId: "u-ml" });
  });

  it("envoie les substituts saisis, un substitut sans denrée par un identifiant vide", () => {
    // Arrange
    const ligne = { ...ligneIngredientVide("a"), substituts: [{ ...ligneSubstitutVide("s"), quantite: "1" },
      choisirDenree(ligneSubstitutVide("t"), DENREE)] };

    // Act
    const saisie = saisieIngredients([ligne]);

    // Assert
    expect(saisie[0]?.substituts).toEqual([{ denreeId: "", quantite: "1", uniteId: "" }, { denreeId: "d-lait", quantite: "", uniteId: "u-l" }]);
  });
});
