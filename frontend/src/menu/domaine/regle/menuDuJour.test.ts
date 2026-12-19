import { describe, expect, it } from "vitest";
import type { MetsDuJour } from "../modele/MenuDuJour";
import { allergenesEcrits, dateLongue } from "./menuDuJour";

const METS: MetsDuJour = { recetteId: "m", nom: "Sauté", typePlat: null, allergenes: [
  { id: "a-soja", libelles: { "fr-CA": "Soja", "en-CA": "Soy" }, presence: "CONTIENT" },
  { id: "a-ble", libelles: { "fr-CA": "Blé" }, presence: "CONTIENT" },
  { id: "a-noix", libelles: {}, presence: "TRACES" }] };

describe("Menu du jour — règles d'affichage (VF-42)", () => {
  it("écrit les allergènes d'une présence dans la langue demandée, en fr-CA à défaut, triés", () => {
    // Act
    const contient = allergenesEcrits(METS, "CONTIENT", "en-CA");

    // Assert
    expect(contient).toEqual(["Blé", "Soy"]);
  });

  it("rend le code de l'allergène s'il n'a aucun libellé, et seulement les traces demandées", () => {
    // Act
    const traces = allergenesEcrits(METS, "TRACES", "fr-CA");

    // Assert
    expect(traces).toEqual(["a-noix"]);
  });

  it("écrit la date en toutes lettres sans décalage de fuseau", () => {
    // Act
    const date = dateLongue("2027-01-01", "fr-CA");

    // Assert
    expect(date).toBe("vendredi 1 janvier 2027");
  });
});
