import { describe, expect, it } from "vitest";
import { versReferences } from "./mappeurCatalogue";

const KG = { id: "u-kg", code: "KG", libelles: { "fr-CA": "kg" }, estEnVigueur: true };
const LAIT = { id: "a-lait", code: "LAIT", libelles: { "fr-CA": "Lait" }, estEnVigueur: true };

describe("mappeur du catalogue", () => {
  it("rend vides les catalogues absents du JSON", () => {
    // Act
    const references = versReferences({});

    // Assert
    expect(references).toEqual({ categories: [], unites: [], allergenes: [], fournisseurs: [] });
  });

  it("reprend les unités et les allergènes transmis", () => {
    // Act
    const references = versReferences({ unites: [KG], allergenes: [LAIT] });

    // Assert
    expect(references).toEqual({ categories: [], unites: [KG], allergenes: [LAIT], fournisseurs: [] });
  });
});
