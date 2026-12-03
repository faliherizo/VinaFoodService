import { describe, expect, it } from "vitest";
import { libelleTraduit } from "./libelleTraduit";

describe("libelleTraduit", () => {
  it("rend le libellé de la langue demandée", () => {
    // Act
    const libelle = libelleTraduit({ "fr-CA": "Centre hospitalier", "en-CA": "Hospital" }, "en-CA", "CH");

    // Assert
    expect(libelle).toBe("Hospital");
  });

  it("se replie sur le français canadien", () => {
    // Act
    const libelle = libelleTraduit({ "fr-CA": "Centre hospitalier" }, "en-CA", "CH");

    // Assert
    expect(libelle).toBe("Centre hospitalier");
  });

  it("se replie sur le code sans aucun libellé", () => {
    // Act
    const libelle = libelleTraduit({}, "en-CA", "CH");

    // Assert
    expect(libelle).toBe("CH");
  });
});
