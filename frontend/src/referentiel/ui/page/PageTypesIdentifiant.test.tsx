import { screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { rendreRoute } from "../../../test/rendu";
import { TypesIdentifiantMemoire } from "../../../test/TypesIdentifiantMemoire";

const TYPES = new TypesIdentifiantMemoire([
  { id: "t-nas", code: "NAS", libelles: { "fr-CA": "Numéro d'assurance sociale", "en-CA": "Social insurance number" }, sensibilite: "ELEVEE", estActif: false },
  { id: "t-matricule", code: "MATRICULE", libelles: { "fr-CA": "Matricule d'employé" }, sensibilite: "MODEREE", estActif: true },
]);

describe("PageTypesIdentifiant", () => {
  it("liste les types configurés par le tenant avec leur sensibilité et leur état", async () => {
    // Act
    const { container } = rendreRoute("/administration/types-identifiant", { typesIdentifiant: TYPES });

    // Assert
    const lignes = within(await screen.findByRole("table")).getAllByRole("row");
    expect(lignes[1]).toHaveTextContent("NASNuméro d'assurance socialeÉlevéeInactif");
    expect(lignes[2]).toHaveTextContent("MATRICULEMatricule d'employéModéréeActif");
    expect(await violations(container)).toEqual([]);
  });

  it("affiche les libellés dans la langue de l'interface", async () => {
    // Act
    rendreRoute("/administration/types-identifiant", { typesIdentifiant: TYPES, langue: "en-CA" });

    // Assert
    expect(await screen.findByText("Social insurance number")).toBeInTheDocument();
  });

  it("indique qu'aucun type n'est configuré", async () => {
    // Act
    rendreRoute("/administration/types-identifiant", { typesIdentifiant: new TypesIdentifiantMemoire([]) });

    // Assert
    expect(await screen.findByText("Aucun type d'identifiant n'est configuré pour votre organisation.")).toBeInTheDocument();
  });

  it("annonce un refus d'accès", async () => {
    // Act
    rendreRoute("/administration/types-identifiant", {
      typesIdentifiant: new TypesIdentifiantMemoire(new ErreurApi(403, "commun.securite.acces-refuse")),
    });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("donne un message générique pour une erreur imprévue", async () => {
    // Act
    rendreRoute("/administration/types-identifiant", { typesIdentifiant: new TypesIdentifiantMemoire(new Error("réseau")) });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Une erreur inattendue s'est produite. Réessayez plus tard.");
  });
});
