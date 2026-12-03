import { describe, expect, it } from "vitest";
import { dessinCodeQr, MARGE_CODE_QR } from "./codeQr";

describe("dessinCodeQr", () => {
  it("trace chaque module foncé décalé de la zone de silence de quatre modules", () => {
    // Arrange
    const matrice = ["10", "01"];

    // Act
    const dessin = dessinCodeQr(matrice);

    // Assert
    expect(MARGE_CODE_QR).toBe(4);
    expect(dessin).toEqual({ cote: 10, trace: "M4 4h1v1h-1zM5 5h1v1h-1z" });
  });

  it("ne trace rien pour une matrice entièrement claire", () => {
    // Act
    const dessin = dessinCodeQr(["000", "000", "000"]);

    // Assert
    expect(dessin).toEqual({ cote: 11, trace: "" });
  });
});
