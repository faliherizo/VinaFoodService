import { describe, expect, it } from "vitest";
import { versAffectation, versDemandeAffectation, versDemandePartenaire, versPartenaire } from "./mappeurPartenaire";

describe("mappeurPartenaire", () => {
  it("rend null le numéro externe et la fin absents du JSON", () => {
    // Act
    const resultat = [versPartenaire({ id: "p", code: "C", nom: "Cuisine", nature: "PRESTATAIRE" }),
      versAffectation({ id: "a", installationId: "i", debut: "2026-01-01", etat: "A_VENIR", estOuverte: true })];

    // Assert
    expect(resultat).toEqual([{ id: "p", code: "C", nom: "Cuisine", nature: "PRESTATAIRE", numeroExterne: null },
      { id: "a", installationId: "i", debut: "2026-01-01", fin: null, etat: "A_VENIR", estOuverte: true }]);
  });

  it("signale une nature que le client ne connaît pas", () => {
    // Act
    const lire = () => versPartenaire({ id: "p", code: "C", nom: "Cuisine", nature: "SOUS-TRAITANT" });

    // Assert
    expect(lire).toThrow("Nature de partenaire inconnue : SOUS-TRAITANT");
  });

  it("signale un état d'affectation que le client ne connaît pas", () => {
    // Act
    const lire = () => versAffectation({ id: "a", installationId: "i", debut: "2026-01-01", etat: "SUSPENDUE", estOuverte: true });

    // Assert
    expect(lire).toThrow("État d'affectation inconnu : SUSPENDUE");
  });

  it("n'envoie pas les champs facultatifs vides", () => {
    // Act
    const resultat = [versDemandePartenaire({ code: "C", nom: "Cuisine", nature: "PRESTATAIRE", numeroExterne: " " }),
      versDemandeAffectation({ installationId: "", debut: "", fin: "" })];

    // Assert
    expect(resultat).toEqual([{ code: "C", nom: "Cuisine", nature: "PRESTATAIRE" }, {}]);
  });

  it("envoie les champs renseignés", () => {
    // Act
    const resultat = [versDemandePartenaire({ code: "D", nom: "Denrées", nature: "FOURNISSEUR", numeroExterne: "F-1" }),
      versDemandeAffectation({ installationId: "i", debut: "2026-01-01", fin: "2027-01-01" })];

    // Assert
    expect(resultat).toEqual([{ code: "D", nom: "Denrées", nature: "FOURNISSEUR", numeroExterne: "F-1" },
      { installationId: "i", debut: "2026-01-01", fin: "2027-01-01" }]);
  });
});
