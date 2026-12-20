import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { PilotageMemoire, type DonneesPilotage } from "../../../test/PilotageMemoire";
import { rendreRoute } from "../../../test/rendu";

function rendre(donnees: DonneesPilotage = {}) {
  const pilotage = new PilotageMemoire(donnees);
  return { ...rendreRoute("/administration/alertes", { pilotage }), pilotage };
}

async function section() {
  return screen.findByRole("region", { name: "Abonnements par rôle" });
}

describe("PageParametresAlertes — abonnements par rôle (VF-50)", () => {
  it("présente les cibles du premier rôle, tous types sur tous les sites puis site par site, sans violation", async () => {
    // Act
    const { container } = rendre();

    // Assert
    const roles = await section();
    expect(await within(roles).findByLabelText("Rôle")).toHaveValue("r-chef");
    const tous = within(roles).getByRole("group", { name: "Tous les sites" });
    expect(within(tous).getAllByRole("checkbox")).toHaveLength(7);
    expect(within(tous).getByRole("checkbox", { name: "Stock critique" })).toBeChecked();
    expect(within(roles).getByRole("group", { name: "Cafétéria" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("change de rôle et enregistre ses cibles", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre();
    const roles = await section();
    await utilisateur.selectOptions(await within(roles).findByLabelText("Rôle"), "r-gerant");
    const camp = within(roles).getByRole("group", { name: "Camp Lac-Vert" });
    expect(within(within(roles).getByRole("group", { name: "Tous les sites" })).getByRole("checkbox", { name: "Stock critique" })).not.toBeChecked();
    await utilisateur.click(within(camp).getByRole("checkbox", { name: "Écart" }));

    // Act
    await utilisateur.click(within(roles).getByRole("button", { name: "Enregistrer l'abonnement du rôle" }));

    // Assert
    expect(await within(roles).findByText("Abonnement du rôle Gérant prestataire enregistré.")).toBeInTheDocument();
    expect(pilotage.abonnementsDeRoles).toEqual([{ roleId: "r-gerant", cibles: [{ siteId: "s-camp", type: "ECART" }] }]);
  });

  it("annonce un refus d'enregistrement", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ refusAbonnement: new ErreurApi(404, "pilotage.abonnement.role-introuvable") });
    const roles = await section();

    // Act
    await utilisateur.click(await within(roles).findByRole("button", { name: "Enregistrer l'abonnement du rôle" }));

    // Assert
    await waitFor(() => { expect(within(roles).getByText("Ce rôle n'existe pas dans votre organisation.")).toBeInTheDocument(); });
  });

  it("annonce une panne de lecture des abonnements des rôles", async () => {
    // Act
    rendre({ panneAbonnements: new Error("panne") });

    // Assert
    expect(await within(await section()).findByRole("alert")).toBeInTheDocument();
  });

  it("explique que le tenant n'a aucun rôle", async () => {
    // Act
    rendre({ abonnementsRoles: { roles: [], sites: [] } });

    // Assert
    expect(await within(await section()).findByText("Le tenant n'a aucun rôle.")).toBeInTheDocument();
  });
});
