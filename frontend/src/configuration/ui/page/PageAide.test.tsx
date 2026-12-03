import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";

/** Utilisateur qui ne lit que le journal de configuration : l'index ne propose que les écrans de son menu. */
function configurationJournal(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = ["audit.configuration.lire"];
  return configuration;
}

describe("page « Aide » (MT-11, règle 7, UI-65)", () => {
  it("n'indexe que les écrans permis, avec les commandes clavier, sans violation", async () => {
    // Arrange
    const configuration = configurationJournal();

    // Act
    const { container } = rendreRoute("/aide", { configuration });

    // Assert
    expect(await screen.findByRole("button", { name: "Lire l'aide — Journal de configuration" }, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Lire l'aide — Catalogues et correspondances" })).not.toBeInTheDocument();
    expect(screen.getByText("Échap : fermer une fenêtre de dialogue")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("filtre les écrans par mot du titre, sans tenir compte de la casse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/aide");
    await screen.findByRole("button", { name: "Lire l'aide — Journal de configuration" }, { timeout: 5000 });
    await utilisateur.type(screen.getByRole("searchbox", { name: "Chercher un écran" }), "  JOURNAL ");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Chercher" }));

    // Assert
    const liste = screen.getByRole("region", { name: "Aides des écrans" });
    expect(within(liste).getAllByRole("button").map((bouton) => bouton.textContent)).toEqual(["Journal de configuration"]);
  });

  it("annonce qu'aucun écran ne correspond à la recherche", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/aide");
    await utilisateur.type(await screen.findByRole("searchbox", { name: "Chercher un écran" }), "introuvable");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Chercher" }));

    // Assert
    expect(screen.getByRole("status")).toHaveTextContent("Aucun écran ne correspond à votre recherche.");
  });

  it("ouvre l'aide d'un écran en modale, puis la referme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/aide", { configuration: configurationJournal() });
    await utilisateur.click(await screen.findByRole("button", { name: "Lire l'aide — Journal de configuration" }));
    expect(screen.getByRole("dialog", { name: "Aide — Journal de configuration" })).toBeInTheDocument();

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
