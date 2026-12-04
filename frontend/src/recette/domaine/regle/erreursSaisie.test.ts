import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { champDeBase, codesDuGroupe, erreursDeChamp } from "./erreursSaisie";

const REFUS = new ErreurApi(400, "commun.validation.invalide", [
  { champ: "ingredients", code: "recette.ingredients.trop-nombreux" },
  { champ: "ingredients[2].uniteId", code: "recette.ingredient.unite-sans-conversion" },
  { champ: "ingredients[3].uniteId", code: "recette.ingredient.unite-sans-conversion" },
  { champ: "etapes", code: "recette.etape.texte-invalide" },
]);

describe("erreurs de saisie", () => {
  it.each([["ingredients[2].quantite", "ingredients"], ["portion.valeur", "portion"], ["etapes", "etapes"], ["", ""]])(
    "le champ de base de « %s » est « %s »", (chemin, attendu) => {
      // Act
      const champ = champDeBase(chemin);

      // Assert
      expect(champ).toBe(attendu);
    });

  it("rend les codes d'un groupe et de ses lignes, sans doublon", () => {
    // Act
    const codes = codesDuGroupe(REFUS, "ingredients");

    // Assert
    expect(codes).toEqual(["recette.ingredients.trop-nombreux", "recette.ingredient.unite-sans-conversion"]);
  });

  it("n'a aucun code de groupe pour une erreur qui n'est pas un refus de l'API", () => {
    // Act
    const codes = codesDuGroupe(new Error("réseau"), "ingredients");

    // Assert
    expect(codes).toEqual([]);
  });

  it("rend les erreurs de champ d'un refus, aucune pour une autre erreur", () => {
    // Act
    const nombres = [erreursDeChamp(REFUS).length, erreursDeChamp(null).length];

    // Assert
    expect(nombres).toEqual([4, 0]);
  });
});
