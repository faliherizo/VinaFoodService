import { describe, expect, it } from "vitest";
import type { ValeursNutritives } from "../modele/Denree";
import { saisieNutritiveInitiale } from "./saisieNutritive";

const PAR_PORTION: ValeursNutritives = { base: "PORTION", portion: { valeur: 250, uniteId: "u-ml" }, source: "Étiquette",
  reference: "SANTE_CANADA", nutriments: [] };

describe("saisie initiale des valeurs nutritives", () => {
  it("part d'une base de 100 g vide quand rien n'est déclaré", () => {
    // Act
    const saisie = saisieNutritiveInitiale(null);

    // Assert
    expect(saisie).toEqual({ base: "CENT_GRAMMES", portion: "", portionUniteId: "", source: "" });
  });

  it("reprend la portion et la source déclarées", () => {
    // Act
    const saisie = saisieNutritiveInitiale(PAR_PORTION);

    // Assert
    expect(saisie).toEqual({ base: "PORTION", portion: "250", portionUniteId: "u-ml", source: "Étiquette" });
  });

  it("laisse vides la portion et la source absentes d'une base de 100 g", () => {
    // Act
    const saisie = saisieNutritiveInitiale({ ...PAR_PORTION, base: "CENT_GRAMMES", portion: null, source: null });

    // Assert
    expect(saisie).toEqual({ base: "CENT_GRAMMES", portion: "", portionUniteId: "", source: "" });
  });
});
