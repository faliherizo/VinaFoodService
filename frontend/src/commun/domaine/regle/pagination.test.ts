import { describe, expect, it } from "vitest";
import { correspond, decouper, TAILLE_PAGE } from "./pagination";

const ELEMENTS = Array.from({ length: 23 }, (_, rang) => rang);

describe("decouper", () => {
  it("rend dix éléments par page et le nombre de pages", () => {
    // Act
    const deuxieme = decouper(ELEMENTS, 2);

    // Assert
    expect(deuxieme).toEqual({ visibles: ELEMENTS.slice(10, 20), page: 2, totalPages: 3 });
    expect(TAILLE_PAGE).toBe(10);
  });

  it("ramène une page hors bornes et compte une page pour une liste vide", () => {
    // Act
    const pages = [decouper(ELEMENTS, 9).page, decouper(ELEMENTS, 0).page, decouper([], 1).totalPages];

    // Assert
    expect(pages).toEqual([3, 1, 1]);
  });
});

describe("correspond", () => {
  it("ignore la casse, les accents et les espaces du filtre", () => {
    // Act
    const resultats = [correspond("Cafétéria de HULL", " cafeteria "), correspond("Gatineau", "hull"), correspond("Tout", "")];

    // Assert
    expect(resultats).toEqual([true, false, true]);
  });
});
