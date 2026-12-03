import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { rendreRoute } from "../../../test/rendu";
import { sessionOnglet } from "../../../test/sessionOnglet";

describe("Site vitrine (route publique /vitrine)", () => {
  it("présente le produit sans session et sans violation d'accessibilité", async () => {
    // Arrange
    const { container } = rendreRoute("/vitrine", { session: sessionOnglet("") });

    // Act
    const titre = await screen.findByRole("heading", { level: 1, name: "VinaFoodService — l'antibiogouvernance, au quotidien" });

    // Assert
    expect(titre).toBeInTheDocument();
    expect(screen.getAllByRole("heading", { level: 3 })).toHaveLength(6);
    expect(screen.getByRole("navigation", { name: "Navigation de la présentation" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Aller au contenu" })).toHaveAttribute("href", "#contenu-vitrine");
    expect(document.title).toBe("VinaFoodService — Antibiogouvernance");
    expect(await violations(container)).toEqual([]);
  });

  it("mène à la connexion par son appel à l'action", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendreRoute("/vitrine", { session: sessionOnglet("") });

    // Act
    await utilisateur.click(await screen.findByRole("link", { name: "Accéder à l'application" }));

    // Assert
    expect(routeur.state.location.pathname).toBe("/connexion");
  });

  it("annonce chaque preuve par son terme fort, dans la langue choisie", async () => {
    // Arrange
    rendreRoute("/vitrine", { session: sessionOnglet(""), langue: "en-CA" });

    // Act
    const confiance = await screen.findByRole("region", { name: "Security and compliance" });

    // Assert
    expect(within(confiance).getAllByRole("listitem")).toHaveLength(6);
    expect(within(confiance).getByText("Hosted in Canada")).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 1, name: "VinaFoodService — antimicrobial stewardship, every day" })).toBeInTheDocument();
  });

  it("est atteinte depuis la page de connexion", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendreRoute("/connexion", { session: sessionOnglet("") });

    // Act
    await utilisateur.click(await screen.findByRole("link", { name: "Découvrir VinaFoodService" }));

    // Assert
    expect(routeur.state.location.pathname).toBe("/vitrine");
  });
});
