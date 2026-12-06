import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";

describe("PageParametresTableauDeBord", () => {
  it("compose le tableau : retire, ajoute et ordonne les indicateurs", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.retenus = ["COMMANDES_A_VALIDER", "COMMANDES_ENVOYEES"];
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/tableau-de-bord", { configuration });
    const composition = await screen.findByRole("region", { name: "Indicateurs retenus" }, { timeout: 5000 });
    await utilisateur.click(within(composition).getByRole("button", { name: "Monter « Commandes envoyées »" }));
    await utilisateur.click(within(composition).getByRole("checkbox", { name: "Commandes à valider" }));
    await utilisateur.click(within(composition).getByRole("checkbox", { name: "Commandes à valider" }));
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(composition).getByRole("button", { name: "Enregistrer le tableau de bord" }));

    // Assert
    await screen.findByText("Composition propre à votre organisation.");
    expect(configuration.retenus).toEqual(["COMMANDES_ENVOYEES", "COMMANDES_A_VALIDER"]);
  });

  it("descend un indicateur et refuse une composition vide", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.retenus = ["COMMANDES_A_VALIDER"];
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/tableau-de-bord", { configuration });
    const composition = await screen.findByRole("region", { name: "Indicateurs retenus" }, { timeout: 5000 });
    expect(within(composition).getByRole("button", { name: "Descendre « Commandes à valider »" })).toBeDisabled();
    await utilisateur.click(within(composition).getByRole("checkbox", { name: "Commandes envoyées" }));
    await utilisateur.click(within(composition).getByRole("button", { name: "Descendre « Commandes à valider »" }));
    await utilisateur.click(within(composition).getByRole("checkbox", { name: "Commandes à valider" }));
    await utilisateur.click(within(composition).getByRole("checkbox", { name: "Commandes envoyées" }));

    // Act
    await utilisateur.click(within(composition).getByRole("button", { name: "Enregistrer le tableau de bord" }));

    // Assert
    expect(await within(composition).findByRole("alert")).toBeInTheDocument();
  });

  it("annonce la composition par défaut", async () => {
    // Act
    rendreRoute("/administration/tableau-de-bord", { configuration: new ConfigurationMemoire() });

    // Assert
    expect(await screen.findByText("Composition par défaut de la plateforme : tous les indicateurs.", {}, { timeout: 5000 })).toBeInTheDocument();
  });

  it("signale l'échec de lecture du tableau de bord", async () => {
    // Arrange
    const panne = new ConfigurationMemoire();
    panne.lireTableauDeBord = () => Promise.reject(new Error("panne"));

    // Act
    rendreRoute("/administration/tableau-de-bord", { configuration: panne });

    // Assert
    expect(await screen.findByRole("alert", {}, { timeout: 5000 })).toBeInTheDocument();
  });
});
