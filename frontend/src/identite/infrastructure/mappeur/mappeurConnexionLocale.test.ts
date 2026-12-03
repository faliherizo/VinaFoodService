import { describe, expect, it } from "vitest";
import { versPolitiqueMotDePasse } from "./mappeurConnexionLocale";

describe("mappeurConnexionLocale", () => {
  it("reprend la longueur minimale de l'organisation", () => {
    // Act
    const politique = versPolitiqueMotDePasse({ longueurMinimale: 12 });

    // Assert
    expect(politique).toEqual({ longueurMinimale: 12 });
  });
});
