import { screen, within } from "@testing-library/react";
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
  return screen.findByRole("region", { name: "Avis d'alertes par courriel" });
}

describe("PageParametresAlertes — plafond des courriels d'avis (VF-59)", () => {
  it("présente le plafond du tenant et ses bornes, sans violation", async () => {
    // Act
    const { container } = rendre();

    // Assert
    const plafond = await section();
    const champ = await within(plafond).findByLabelText("Courriels par personne et par 24 heures");
    expect(champ).toHaveValue(4);
    expect(champ).toHaveAccessibleDescription("Nombre entier de 1 à 24.");
    expect(await violations(container)).toEqual([]);
  });

  it("enregistre un plafond dans les bornes", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre();
    const plafond = await section();
    const champ = await within(plafond).findByLabelText("Courriels par personne et par 24 heures");
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "6");

    // Act
    await utilisateur.click(within(plafond).getByRole("button", { name: "Enregistrer le plafond" }));

    // Assert
    expect(await within(plafond).findByText("Plafond enregistré.")).toBeInTheDocument();
    expect(pilotage.plafonds).toEqual([6]);
  });

  it("refuse un plafond hors bornes sans l'envoyer, et dit quoi corriger", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage, container } = rendre();
    const plafond = await section();
    const champ = await within(plafond).findByLabelText("Courriels par personne et par 24 heures");
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "30");

    // Act
    await utilisateur.click(within(plafond).getByRole("button", { name: "Enregistrer le plafond" }));

    // Assert
    expect(champ).toHaveAttribute("aria-invalid", "true");
    expect(champ).toHaveAccessibleDescription("Nombre entier de 1 à 24. Saisissez un nombre entier de courriels de 1 à 24.");
    expect(pilotage.plafonds).toEqual([]);
    expect(await violations(container)).toEqual([]);
  });

  it("annonce le refus de l'API", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ refusPlafond: new ErreurApi(403, "pilotage.alertes.hors-portee") });
    const plafond = await section();

    // Act
    await utilisateur.click(await within(plafond).findByRole("button", { name: "Enregistrer le plafond" }));

    // Assert
    expect(await within(plafond).findByRole("alert")).toBeInTheDocument();
  });
});
