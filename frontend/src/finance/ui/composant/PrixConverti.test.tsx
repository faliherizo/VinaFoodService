import { screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { rendreAvecTraductions } from "../../../test/rendu";
import { PrixConverti } from "./PrixConverti";

const TENUE = { prixFacture: 88, devise: "CAD", conversion: null, prixOrigine: null };

describe("PrixConverti", () => {
  it("écrit le prix d'une facture dans la devise de tenue, sans origine", () => {
    // Act
    rendreAvecTraductions(<p data-testid="prix"><PrixConverti ligne={TENUE} /></p>);

    // Assert
    expect(screen.getByTestId("prix")).toHaveTextContent(/^88,00\s\$$/u);
  });

  it("ajoute le prix d'origine et le taux d'une facture étrangère", () => {
    // Arrange
    const etrangere = { ...TENUE, conversion: { devise: "USD", montant: 192, taux: 1.375, dateEffet: "2026-11-27" }, prixOrigine: 64 };

    // Act
    rendreAvecTraductions(<p data-testid="prix"><PrixConverti ligne={etrangere} /></p>);

    // Assert
    expect(screen.getByTestId("prix")).toHaveTextContent(/88,00\s\$Origine : 64,00\s\$\sUS au taux 1,375/u);
  });
});
