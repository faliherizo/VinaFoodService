import { describe, expect, it } from "vitest";
import { normaliserCode } from "./normaliserCode";

describe("normaliserCode", () => {
  it("met le code en majuscules sans espaces de bord", () => {
    // Act
    const code = normaliserCode("  med-4e ");

    // Assert
    expect(code).toBe("MED-4E");
  });
});
