import { describe, expect, it } from "vitest";
import {
  versCorrespondance, versDemandeCatalogue, versDemandeCorrespondance, versDemandeModificationValeur, versDemandeValeur, versLibelles,
  versPage, versValeur,
} from "./mappeurCatalogue";

const VALEUR = { id: "v", catalogueId: "c", code: "SARM", libelles: { "fr-CA": "SARM" }, ordre: 2, effetDu: "2020-01-01", estEnVigueur: true,
  estSuspendue: false };

describe("mappeurCatalogue", () => {
  it("n'envoie pas un libellé anglais vide", () => {
    // Act
    const libelles = versLibelles({ francais: "Classes d'antibiotiques", anglais: "  " });

    // Assert
    expect(libelles).toEqual({ "fr-CA": "Classes d'antibiotiques" });
  });

  it("envoie les deux libellés saisis", () => {
    // Act
    const demande = versDemandeCatalogue({ code: "classe-antibiotique", libelles: { francais: "Classes d'antibiotiques", anglais: "Antibiotic classes" } });

    // Assert
    expect(demande).toEqual({ code: "classe-antibiotique", libelles: { "fr-CA": "Classes d'antibiotiques", "en-CA": "Antibiotic classes" } });
  });

  it("n'envoie ni ordre ni date d'effet vides pour une valeur", () => {
    // Act
    const demande = versDemandeValeur({ code: "CONTACT", libelles: { francais: "Contact", anglais: "" }, ordre: " ", effetDu: "" });

    // Assert
    expect(demande).toEqual({ code: "CONTACT", libelles: { "fr-CA": "Contact" } });
  });

  it("n'envoie pas d'ordre vide pour modifier une valeur", () => {
    // Act
    const demande = versDemandeModificationValeur({ libelles: { francais: "Contact", anglais: "Contact EN" }, ordre: "" });

    // Assert
    expect(demande).toEqual({ libelles: { "fr-CA": "Contact", "en-CA": "Contact EN" } });
  });

  it("envoie l'ordre modifié en nombre", () => {
    // Act
    const demande = versDemandeModificationValeur({ libelles: { francais: "Contact", anglais: "" }, ordre: "4" });

    // Assert
    expect(demande).toEqual({ libelles: { "fr-CA": "Contact" }, ordre: 4 });
  });

  it("envoie l'ordre en nombre et la date d'effet saisis", () => {
    // Act
    const demande = versDemandeValeur({ code: "CONTACT", libelles: { francais: "Contact", anglais: "" }, ordre: "7", effetDu: "2027-01-01" });

    // Assert
    expect(demande).toEqual({ code: "CONTACT", libelles: { "fr-CA": "Contact" }, ordre: 7, effetDu: "2027-01-01" });
  });

  it("n'envoie ni cible ni date d'effet non choisies pour une correspondance", () => {
    // Act
    const demande = versDemandeCorrespondance({ systemeSource: "SIL-P", codeSource: "MRSA", valeurId: "", effetDu: "" });

    // Assert
    expect(demande).toEqual({ systemeSource: "SIL-P", codeSource: "MRSA" });
  });

  it("envoie la cible et la date d'effet choisies", () => {
    // Act
    const demande = versDemandeCorrespondance({ systemeSource: "SIL-P", codeSource: "MRSA", valeurId: "v", effetDu: "2027-01-01" });

    // Assert
    expect(demande).toEqual({ systemeSource: "SIL-P", codeSource: "MRSA", valeurId: "v", effetDu: "2027-01-01" });
  });

  it("traduit une valeur sans date de retrait et conserve celle d'une valeur retirée", () => {
    // Act
    const valeurs = [versValeur(VALEUR), versValeur({ ...VALEUR, effetAu: "2026-01-01" })];

    // Assert
    expect(valeurs.map((valeur) => valeur.effetAu)).toEqual([null, "2026-01-01"]);
  });

  it("traduit une correspondance ouverte et une correspondance remplacée", () => {
    // Arrange
    const ouverte = { id: "k", catalogueId: "c", systemeSource: "SIL-P", codeSource: "MRSA", valeurId: "v", codeValeur: "SARM",
      effetDu: "2020-01-01", estEnVigueur: true };

    // Act
    const correspondances = [versCorrespondance(ouverte), versCorrespondance({ ...ouverte, effetAu: "2026-01-01" })];

    // Assert
    expect(correspondances.map((correspondance) => correspondance.effetAu)).toEqual([null, "2026-01-01"]);
  });

  it("ne garde de la page que les éléments convertis, la page et le nombre de pages", () => {
    // Act
    const page = versPage({ elements: [VALEUR], page: 2, taille: 1, total: 3, totalPages: 3 }, versValeur);

    // Assert
    expect(page).toEqual({ elements: [{ ...VALEUR, effetAu: null }], page: 2, totalPages: 3 });
  });
});
