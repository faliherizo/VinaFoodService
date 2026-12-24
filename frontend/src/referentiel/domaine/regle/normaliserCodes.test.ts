import { describe, expect, it } from "vitest";
import { normaliserCodeCatalogue, normaliserCodeMajuscule } from "./normaliserCodes";

describe("normaliserCodes", () => {
  it("met un code de catalogue en minuscules sans espaces de bord", () => {
    // Act
    const code = normaliserCodeCatalogue("  Famille-Aliments ");

    // Assert
    expect(code).toBe("famille-aliments");
  });

  it("met un code de valeur ou de système en majuscules sans espaces de bord", () => {
    // Act
    const code = normaliserCodeMajuscule(" fourn-a ");

    // Assert
    expect(code).toBe("FOURN-A");
  });
});
