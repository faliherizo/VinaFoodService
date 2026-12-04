import { describe, expect, it } from "vitest";
import { versDemandeContrat, versDemandePrixConvenu, versNombre, versReferences } from "./mappeurTarification";

describe("mappeurTarification", () => {
  it.each([
    ["25", 25],
    [" 2,5 ", 2.5],
    ["113.9", 113.9],
    ["", null],
    ["   ", null],
    ["abc", null],
  ])("lit la saisie « %s » comme un nombre", (saisie, attendu) => {
    // Act
    const nombre = versNombre(saisie);

    // Assert
    expect(nombre).toBe(attendu);
  });

  it("rend vides les références absentes, et le périmètre le plus étroit s'il manque", () => {
    // Act
    const references = versReferences({ fournisseurs: null });

    // Assert
    expect(references).toEqual({ fournisseurs: [], sites: [], perimetre: "SITES" });
  });

  it("garde le périmètre rendu par le serveur", () => {
    // Act
    const references = versReferences({ perimetre: "FOURNISSEUR" });

    // Assert
    expect(references.perimetre).toBe("FOURNISSEUR");
  });

  it("envoie null pour un fournisseur ou une date non saisis, pour que le serveur nomme le champ", () => {
    // Act
    const demande = versDemandeContrat({ fournisseurId: "", numero: "CA-1", debut: "", fin: "", siteIds: [] });

    // Assert
    expect(demande).toEqual({ fournisseurId: null, numero: "CA-1", debut: null, fin: null, siteIds: [] });
  });

  it("envoie le contrat saisi tel quel", () => {
    // Act
    const demande = versDemandeContrat({ fournisseurId: "f", numero: "CA-1", debut: "2026-01-01", fin: "2027-12-31", siteIds: ["s"] });

    // Assert
    expect(demande).toEqual({ fournisseurId: "f", numero: "CA-1", debut: "2026-01-01", fin: "2027-12-31", siteIds: ["s"] });
  });

  it("convertit le prix et la tolérance d'un prix convenu", () => {
    // Act
    const demande = versDemandePrixConvenu({ codeProduit: "DN-44120", prix: "88,00", tolerance: "" });

    // Assert
    expect(demande).toEqual({ codeProduit: "DN-44120", prix: 88, tolerance: null });
  });
});
