import { describe, expect, it } from "vitest";
import { decalerDate, joursDuCycle, libelleJournee } from "./calendrier";

const JOURNEES = [{ id: "j", code: "BBQ", libelles: { "fr-CA": "Barbecue", "en-CA": "BBQ night" }, estEnVigueur: true }];

describe("calendrier", () => {
  it.each([["2027-01-04", 27, "2027-01-31"], ["2027-03-10", 1, "2027-03-11"], ["2027-12-31", 1, "2028-01-01"], ["2028-02-28", 1, "2028-02-29"]])(
    "décale %s de %i jours", (date, jours, attendue) => {
      // Act
      const decalee = decalerDate(date, jours);

      // Assert
      expect(decalee).toBe(attendue);
    });

  it("propose les jours 1 à la durée du cycle", () => {
    // Act
    const jours = joursDuCycle(3);

    // Assert
    expect(jours).toEqual([1, 2, 3]);
  });

  it("ne propose aucun jour pour une durée nulle", () => {
    // Act
    const jours = joursDuCycle(0);

    // Assert
    expect(jours).toEqual([]);
  });

  it("traduit une journée thématique connue", () => {
    // Act
    const libelle = libelleJournee(JOURNEES, "j", "en-CA");

    // Assert
    expect(libelle).toBe("BBQ night");
  });

  it("rend l'identifiant d'une journée absente du catalogue", () => {
    // Act
    const libelle = libelleJournee(JOURNEES, "retiree", "fr-CA");

    // Assert
    expect(libelle).toBe("retiree");
  });
});
