import { describe, expect, it } from "vitest";
import type { TypesPrevision } from "../modele/Prevision";
import { decalerJour, ecartSigne, jourCivil, libelleType, pourcentageSigne, tousLesTypes, typesDeLaNature } from "./prevision";

const TYPES: TypesPrevision = {
  repas: [{ id: "r", code: "DINER", libelles: { "fr-CA": "Dîner", "en-CA": "Lunch" }, estEnVigueur: true }],
  travaux: [{ id: "t", code: "ARRET", libelles: {}, estEnVigueur: true }, { id: "t2", code: "VIEUX", libelles: {}, estEnVigueur: false }],
  evenements: [{ id: "e", code: "FEU", libelles: { "fr-CA": "Feu" }, estEnVigueur: true }],
};

describe("règles de la prévision", () => {
  it("décale une date civile sans effet d'heure avancée", () => {
    // Act
    const jour = decalerJour("2026-11-01", 6);

    // Assert
    expect(jour).toBe("2026-11-07");
  });

  it("rend le jour civil local d'un instant", () => {
    // Act
    const jour = jourCivil(new Date(2026, 0, 5, 23, 30));

    // Assert
    expect(jour).toBe("2026-01-05");
  });

  it("libelle un type dans la langue, à défaut son code, son identifiant, ou rien sans type", () => {
    // Act
    const libelles = [libelleType(TYPES.repas, "r", "en-CA"), libelleType(TYPES.travaux, "t", "fr-CA"),
      libelleType(TYPES.repas, "inconnu", "fr-CA"), libelleType(TYPES.repas, null, "fr-CA")];

    // Assert
    expect(libelles).toEqual(["Lunch", "ARRET", "inconnu", ""]);
  });

  it("propose les seuls types en vigueur de la nature choisie", () => {
    // Act
    const proposes = [typesDeLaNature(TYPES, "TRAVAUX"), typesDeLaNature(TYPES, "EVENEMENT"), typesDeLaNature(TYPES, "AUTRE")];

    // Assert
    expect(proposes.map((types) => types.map((type) => type.id))).toEqual([["t"], ["e"], []]);
  });

  it("réunit tous les types pour libeller un facteur", () => {
    // Act
    const types = tousLesTypes(TYPES);

    // Assert
    expect(types.map((type) => type.id)).toEqual(["r", "t", "t2", "e"]);
  });

  it("signe un écart et un pourcentage avec le vrai signe moins", () => {
    // Act
    const signes = [ecartSigne(4, String), ecartSigne(-10, String), ecartSigne(0, String), pourcentageSigne(10, "en-CA"),
      pourcentageSigne(-40, "en-CA")];

    // Assert
    expect(signes).toEqual(["+4", "−10", "0", "+10%", "−40%"]);
  });
});
