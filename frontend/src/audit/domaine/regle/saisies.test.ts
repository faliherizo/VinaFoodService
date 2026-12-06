import { describe, expect, it } from "vitest";
import { cleNature, criteresSaisies, versAdresseSaisies } from "./saisies";

describe("règles du journal des saisies", () => {
  it("lit les critères de l'adresse et ignore une nature inconnue ou une date mal formée", () => {
    // Arrange
    const adresse = new URLSearchParams("nature=meteo&objet= s|j|d &debut=hier&fin=2026-12-05&page=0");

    // Act
    const lus = criteresSaisies((nom) => adresse.get(nom));

    // Assert
    expect(lus).toEqual({ criteres: { nature: "", objet: "s|j|d", debut: "", fin: "2026-12-05" }, page: 1 });
  });

  it("lit une nature connue et la page", () => {
    // Arrange
    const adresse = new URLSearchParams("nature=production.repas&debut=2026-12-01&page=4");

    // Act
    const lus = criteresSaisies((nom) => adresse.get(nom));

    // Assert
    expect(lus).toEqual({ criteres: { nature: "production.repas", objet: "", debut: "2026-12-01", fin: "" }, page: 4 });
  });

  it("n'écrit dans l'adresse que les critères saisis et une page au-delà de la première", () => {
    // Act
    const adresse = versAdresseSaisies({ nature: "", objet: "o", debut: "", fin: "" }, 1);

    // Assert
    expect(adresse).toEqual({ objet: "o" });
  });

  it("fait d'une nature une clé de libellé sans niveau", () => {
    // Act
    const cle = cleNature("prevision.presence-reelle");

    // Assert
    expect(cle).toBe("prevision_presence-reelle");
  });
});
