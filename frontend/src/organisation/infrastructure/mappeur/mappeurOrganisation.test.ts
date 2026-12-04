import { describe, expect, it } from "vitest";
import type { NouvelleInstallation } from "../../domaine/modele/Installation";
import {
  versDemandeInstallation, versDemandeLieuStockage, versDemandeModificationInstallation, versInstallation, versLieuStockage, versParametres,
} from "./mappeurOrganisation";

const SITE = { id: "i", code: "CAMP-NORD", nom: "Camp Nord", activeDu: "2020-01-01", estActive: true, fuseau: "America/Toronto",
  version: 3 };
const VIDE: NouvelleInstallation = { code: "CAMP-NORD", nom: "Camp Nord", activeDu: "", typeId: "", regionId: "", fuseau: "", capacite: "" };

describe("mappeurOrganisation", () => {
  it("traduit un site dont les champs facultatifs sont absents par null", () => {
    // Act
    const installation = versInstallation(SITE);

    // Assert
    expect(installation).toEqual({ ...SITE, activeAu: null, typeId: null, regionId: null, capacite: null });
  });

  it("conserve le type, la région, la capacité et la date de fermeture du site", () => {
    // Act
    const installation = versInstallation({ ...SITE, activeAu: "2027-01-01", estActive: false, typeId: "t", regionId: "r", capacite: 240 });

    // Assert
    expect(installation).toEqual({ ...SITE, activeAu: "2027-01-01", estActive: false, typeId: "t", regionId: "r", capacite: 240 });
  });

  it("conserve les deux catalogues désignés et rend null une désignation absente", () => {
    // Act
    const [deux, aucune] = [versParametres({ catalogueTypesInstallationId: "k", catalogueTypesLieuxId: "l", catalogues: [] }),
      versParametres({ catalogues: [] })];

    // Assert
    expect(deux).toEqual({ catalogueTypesInstallationId: "k", catalogueTypesLieuxId: "l", catalogues: [] });
    expect(aucune).toEqual({ catalogueTypesInstallationId: null, catalogueTypesLieuxId: null, catalogues: [] });
  });

  it("n'envoie aucun champ facultatif vide, même une capacité faite d'espaces", () => {
    // Act
    const demande = versDemandeInstallation({ ...VIDE, capacite: "  " });

    // Assert
    expect(demande).toEqual({ code: "CAMP-NORD", nom: "Camp Nord" });
  });

  it("envoie la date, le type, la région, le fuseau et la capacité numérique choisis", () => {
    // Act
    const demande = versDemandeInstallation({ ...VIDE, activeDu: "2027-04-01", typeId: "t", regionId: "r", fuseau: "America/Montreal",
      capacite: "240" });

    // Assert
    expect(demande).toEqual({ code: "CAMP-NORD", nom: "Camp Nord", activeDu: "2027-04-01", typeId: "t", regionId: "r",
      fuseau: "America/Montreal", capacite: 240 });
  });

  it("n'envoie le type d'un lieu de stockage que s'il est choisi", () => {
    // Act
    const [sansType, type] = [versDemandeLieuStockage({ code: "FROID", nom: "Chambre froide", typeId: "" }),
      versDemandeLieuStockage({ code: "FROID", nom: "Chambre froide", typeId: "t" })];

    // Assert
    expect(sansType).toEqual({ code: "FROID", nom: "Chambre froide" });
    expect(type).toEqual({ code: "FROID", nom: "Chambre froide", typeId: "t" });
  });

  it("traduit un lieu de stockage sans type par null", () => {
    // Act
    const lieu = versLieuStockage({ id: "l", installationId: "i", code: "SEC", nom: "Réserve" });

    // Assert
    expect(lieu.typeId).toBeNull();
  });

  it("envoie la région et la capacité saisies lors d'une modification", () => {
    // Act
    const demande = versDemandeModificationInstallation({ nom: "Camp Nord", fuseau: "America/Toronto", regionId: "r", capacite: "120" });

    // Assert
    expect(demande).toEqual({ nom: "Camp Nord", fuseau: "America/Toronto", regionId: "r", capacite: 120 });
  });
});
