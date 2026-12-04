import { describe, expect, it } from "vitest";
import { fuseauxProposes, peutEtreFermee, peutEtreModifiee, type Installation } from "./Installation";

const OUVERT: Installation = { id: "i", code: "CAMP-NORD", nom: "Camp Nord", activeDu: "2020-01-01", activeAu: null, estActive: true,
  typeId: null, regionId: null, fuseau: "America/Toronto", capacite: null, version: 0 };

describe("Installation", () => {
  it("peut être fermée tant qu'aucune fermeture n'est enregistrée", () => {
    // Act
    const resultat = peutEtreFermee(OUVERT);

    // Assert
    expect(resultat).toBe(true);
  });

  it("ne se ferme qu'une fois", () => {
    // Act
    const resultat = peutEtreFermee({ ...OUVERT, activeAu: "2027-03-31" });

    // Assert
    expect(resultat).toBe(false);
  });

  it("se modifie tant qu'aucune fermeture n'est enregistrée, plus après", () => {
    // Act
    const [ouvert, ferme] = [peutEtreModifiee(OUVERT), peutEtreModifiee({ ...OUVERT, activeAu: "2027-03-31" })];

    // Assert
    expect([ouvert, ferme]).toEqual([true, false]);
  });

  it("propose les fuseaux IANA géographiques sans doublon pour un fuseau connu", () => {
    // Act
    const fuseaux = fuseauxProposes("America/Toronto").map((fuseau) => fuseau.valeur);

    // Assert
    expect(fuseaux.filter((fuseau) => fuseau === "America/Toronto")).toHaveLength(1);
    expect(fuseaux.some((fuseau) => fuseau.startsWith("Etc/") || !fuseau.includes("/"))).toBe(false);
  });

  it("conserve en tête un fuseau enregistré que l'environnement ne connaît plus", () => {
    // Act
    const [premier] = fuseauxProposes("Mars/Olympus");

    // Assert
    expect(premier).toEqual({ valeur: "Mars/Olympus", libelle: "Mars/Olympus" });
  });
});
