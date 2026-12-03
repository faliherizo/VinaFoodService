import { describe, expect, it } from "vitest";
import { versDemandeInstallation, versInstallation, versParametres } from "./mappeurOrganisation";

describe("mappeurOrganisation", () => {
  it("traduit une installation ouverte et sans type dont activeAu et typeId sont absents", () => {
    // Act
    const installation = versInstallation({ id: "i", code: "HGAT", nom: "Hôpital", activeDu: "2020-01-01", estActive: true });

    // Assert
    expect(installation.activeAu).toBeNull();
    expect(installation.typeId).toBeNull();
  });

  it("conserve le type de l'installation", () => {
    // Act
    const installation = versInstallation({ id: "i", code: "HGAT", nom: "H", activeDu: "2020-01-01", estActive: true, typeId: "t" });

    // Assert
    expect(installation.typeId).toBe("t");
  });

  it("conserve le catalogue désigné", () => {
    // Act
    const parametres = versParametres({ catalogueTypesInstallationId: "k", catalogues: [] });

    // Assert
    expect(parametres.catalogueTypesInstallationId).toBe("k");
  });

  it("conserve la date de fermeture", () => {
    // Act
    const installation = versInstallation({ id: "i", code: "HGAT", nom: "H", activeDu: "2020-01-01", activeAu: "2027-01-01", estActive: false });

    // Assert
    expect(installation.activeAu).toBe("2027-01-01");
  });

  it("n'envoie pas de date d'ouverture vide", () => {
    // Act
    const demande = versDemandeInstallation({ code: "HGAT", nom: "Hôpital", activeDu: "", typeId: "" });

    // Assert
    expect(demande).toEqual({ code: "HGAT", nom: "Hôpital" });
  });

  it("envoie la date d'ouverture et le type choisis", () => {
    // Act
    const demande = versDemandeInstallation({ code: "HGAT", nom: "Hôpital", activeDu: "2027-04-01", typeId: "t" });

    // Assert
    expect(demande).toEqual({ code: "HGAT", nom: "Hôpital", activeDu: "2027-04-01", typeId: "t" });
  });
});
