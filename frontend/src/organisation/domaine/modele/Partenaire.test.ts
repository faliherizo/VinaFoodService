import { describe, expect, it } from "vitest";
import { deNature, dessertDesSites, peutEtreTerminee, sitesAffectables, type Affectation, type Partenaire } from "./Partenaire";

const PRESTATAIRE: Partenaire = { id: "p", code: "CUISINE", nom: "Cuisine", nature: "PRESTATAIRE", numeroExterne: null };
const FOURNISSEUR: Partenaire = { id: "f", code: "DENREES", nom: "Denrées", nature: "FOURNISSEUR", numeroExterne: "F-1" };
const OUVERTE: Affectation = { id: "a", installationId: "i", debut: "2026-01-01", fin: null, etat: "EN_COURS", estOuverte: true };

describe("Partenaire", () => {
  it.each([[PRESTATAIRE, true], [FOURNISSEUR, false]])("seul un prestataire dessert des sites (%s)", (partenaire, attendu) => {
    // Act
    const resultat = dessertDesSites(partenaire);

    // Assert
    expect(resultat).toBe(attendu);
  });

  it.each([[OUVERTE, true], [{ ...OUVERTE, fin: "2027-01-01", estOuverte: false }, false]])("une affectation sans fin se termine (%s)", (affectation, attendu) => {
    // Act
    const resultat = peutEtreTerminee(affectation);

    // Assert
    expect(resultat).toBe(attendu);
  });

  it("ne propose à l'affectation que les sites actifs", () => {
    // Arrange
    const actif = { id: "i", code: "CAMP", nom: "Camp", activeDu: "2020-01-01", activeAu: null, estActive: true, typeId: null,
      regionId: null, fuseau: "America/Toronto", capacite: null, version: 0 };

    // Act
    const sites = sitesAffectables([actif, { ...actif, id: "f", estActive: false }]);

    // Assert
    expect(sites).toEqual([actif]);
  });

  it("filtre les partenaires d'une nature", () => {
    // Act
    const fournisseurs = deNature([PRESTATAIRE, FOURNISSEUR], "FOURNISSEUR");

    // Assert
    expect(fournisseurs).toEqual([FOURNISSEUR]);
  });
});
