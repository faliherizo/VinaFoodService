import { describe, expect, it } from "vitest";
import { TAILLE_MAXIMALE_FICHIER } from "../modele/Reprise";
import { actionDuLot, estTropVolumineux, jourDe, numeroLot, proposeActivation, proposeDateOuverture } from "./reprise";

describe("règles de la reprise des données", () => {
  it("numérote un lot sur quatre chiffres", () => {
    // Act
    const numeros = [numeroLot(12), numeroLot(12345)];

    // Assert
    expect(numeros).toEqual(["L-0012", "L-12345"]);
  });

  it("offre l'application avant la première, le rejeu ensuite ou après un rejet", () => {
    // Act
    const actions = (["VALIDE", "VALIDE_AVEC_ERREURS", "APPLIQUE", "REJETE"] as const).map(actionDuLot);

    // Assert
    expect(actions).toEqual(["appliquer", "appliquer", "rejouer", "rejouer"]);
  });

  it("propose la date d'ouverture au type publié comme daté, à aucun autre", () => {
    // Arrange
    const type = { colonnes: [], cleNaturelle: "x" };
    const types = [{ ...type, type: "denrees", accepteDateOuverture: false }, { ...type, type: "inventaire-ouverture", accepteDateOuverture: true }];

    // Act
    const propositions = ["denrees", "inventaire-ouverture", ""].map((choisi) => proposeDateOuverture(types, choisi));

    // Assert
    expect(propositions).toEqual([false, true, false]);
  });

  it("refuse un fichier de plus de 1 Mio, accepte la borne", () => {
    // Act
    const refus = [estTropVolumineux(new Blob([new Uint8Array(TAILLE_MAXIMALE_FICHIER)])),
      estTropVolumineux(new Blob([new Uint8Array(TAILLE_MAXIMALE_FICHIER + 1)]))];

    // Assert
    expect(refus).toEqual([false, true]);
  });

  it("ne propose l'activation qu'aux recettes", () => {
    // Act
    const propositions = [proposeActivation("recettes"), proposeActivation("denrees")];

    // Assert
    expect(propositions).toEqual([true, false]);
  });
});

describe("jour d'un instant", () => {
  it("écrit le jour dans la langue de l'interface, ou l'instant illisible tel quel", () => {
    // Act
    const jours = [jourDe("2026-12-03T15:00:00Z", "fr-CA"), jourDe("pas une date", "fr-CA")];

    // Assert
    expect(jours).toEqual(["2026-12-03", "pas une date"]);
  });
});
