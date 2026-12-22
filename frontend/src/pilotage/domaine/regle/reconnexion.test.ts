import { describe, expect, it } from "vitest";
import { attenteReconnexion } from "./reconnexion";

describe("attenteReconnexion — reprise du flux du compteur (VF-77)", () => {
  it("attend entre une demi-seconde et une seconde avant la première tentative", () => {
    // Act
    const attentes = [attenteReconnexion(0, 0), attenteReconnexion(0, 0.999_999)];

    // Assert
    expect(attentes).toEqual([500, 1_000]);
  });

  it("double le plafond de l'attente à chaque échec", () => {
    // Act
    const attentes = [attenteReconnexion(1, 1), attenteReconnexion(2, 1), attenteReconnexion(3, 1)];

    // Assert
    expect(attentes).toEqual([2_000, 4_000, 8_000]);
  });

  it("n'attend jamais plus d'une minute", () => {
    // Act
    const attentes = [attenteReconnexion(6, 1), attenteReconnexion(60, 1)];

    // Assert
    expect(attentes).toEqual([60_000, 60_000]);
  });

  it("n'attend jamais moins que le délai imposé par le serveur", () => {
    // Act
    const attentes = [attenteReconnexion(0, 0, 60_000), attenteReconnexion(3, 1, 1_000), attenteReconnexion(0, 0, null)];

    // Assert
    expect(attentes).toEqual([60_000, 8_000, 500]);
  });

  it("borne le tirage au hasard et un rang négatif", () => {
    // Act
    const attentes = [attenteReconnexion(-3, -1), attenteReconnexion(0, 7)];

    // Assert
    expect(attentes).toEqual([500, 1_000]);
  });
});
