import { describe, expect, it } from "vitest";
import { formaterDecimal, formaterFacteur, formaterQuantite } from "./formatage";

const ESPACE = /\s/g;

describe("formatage", () => {
  it("écrit une quantité au millième au plus, selon la langue", () => {
    // Act
    const quantites = [formaterQuantite(7400, "fr-CA"), formaterQuantite(0.8885, "fr-CA"), formaterQuantite(22.2, "en-CA")];

    // Assert
    expect(quantites.map((quantite) => quantite.replace(ESPACE, " "))).toEqual(["7 400", "0,889", "22.2"]);
  });

  it("écrit un facteur à quatre décimales au plus", () => {
    // Act
    const facteur = formaterFacteur(2.96123, "fr-CA");

    // Assert
    expect(facteur).toBe("2,9612");
  });

  it("écrit un décimal à deux décimales au plus", () => {
    // Act
    const decimal = formaterDecimal(85.5, "fr-CA");

    // Assert
    expect(decimal).toBe("85,5");
  });
});
