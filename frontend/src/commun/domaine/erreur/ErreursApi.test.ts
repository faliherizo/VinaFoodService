import { describe, expect, it } from "vitest";
import { ErreurApi } from "./ErreursApi";

describe("ErreurApi", () => {
  it("retrouve le code d'erreur d'un champ", () => {
    // Arrange
    const erreur = new ErreurApi(400, "commun.validation.invalide", [{ champ: "motif", code: "patient.demasquage.motif-requis" }]);

    // Act
    const code = erreur.erreurDuChamp("motif");

    // Assert
    expect(code).toBe("patient.demasquage.motif-requis");
    expect(erreur.erreurDuChamp("nom")).toBeUndefined();
  });

  it("retrouve tous les codes d'un champ, dans l'ordre reçu", () => {
    // Arrange
    const erreur = new ErreurApi(400, "commun.validation.invalide", [{ champ: "motDePasse", code: "identite.mot-de-passe.majuscule" },
      { champ: "organisation", code: "identite.connexion.organisation-invalide" }, { champ: "motDePasse", code: "identite.mot-de-passe.chiffre" }]);

    // Act
    const codes = erreur.erreursDuChamp("motDePasse");

    // Assert
    expect(codes).toEqual(["identite.mot-de-passe.majuscule", "identite.mot-de-passe.chiffre"]);
    expect(erreur.erreursDuChamp("identifiant")).toEqual([]);
  });
});
