import { describe, expect, it } from "vitest";
import { capacites } from "./perimetre";

const TOUT = { peutCharger: true, peutEcrire: true };
const RIEN = { peutCharger: false, peutEcrire: false };

describe("capacites", () => {
  it("garde toutes les permissions sur tout le tenant", () => {
    // Act
    const resultat = capacites("TENANT", TOUT);

    // Assert
    expect(resultat).toEqual({ peutCharger: true, peutEcrire: true, voitContrats: true });
  });

  it("ouvre au fournisseur le chargement seul, sans les contrats", () => {
    // Act
    const resultat = capacites("FOURNISSEUR", TOUT);

    // Assert
    expect(resultat).toEqual({ peutCharger: true, peutEcrire: false, voitContrats: false });
  });

  it("limite les sites à la lecture des prix et des contrats", () => {
    // Act
    const resultat = capacites("SITES", TOUT);

    // Assert
    expect(resultat).toEqual({ peutCharger: false, peutEcrire: false, voitContrats: true });
  });

  it("ne propose rien sans les permissions, même sur tout le tenant", () => {
    // Act
    const resultat = capacites("TENANT", RIEN);

    // Assert
    expect(resultat).toEqual({ peutCharger: false, peutEcrire: false, voitContrats: true });
  });
});
