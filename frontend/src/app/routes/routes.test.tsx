import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createMemoryRouter, RouterProvider } from "react-router";
import { describe, expect, it, vi } from "vitest";
import { violations } from "../../test/accessibilite";
import { rendreAvecTraductions, rendreRoute, sessionPlateforme } from "../../test/rendu";
import { routes } from "./routes";

describe("routes", () => {
  it("mène au tableau de bord par défaut (UI-01) ; aucun indicateur codé avant le lot D", async () => {
    // Act
    const { container } = rendreRoute("/");

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Tableau de bord" })).toBeInTheDocument();
    expect(screen.getByRole("navigation", { name: "Fil d'Ariane" })).toHaveTextContent("Vue d'ensemble");
    expect(await violations(container)).toEqual([]);
  });

  it("situe la vue dans le fil d'Ariane et mène à l'accueil", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/aide");
    const fil = screen.getByRole("navigation", { name: "Fil d'Ariane" });

    // Act
    await utilisateur.click(within(fil).getByRole("link", { name: "Accueil" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Tableau de bord" })).toBeInTheDocument();
    expect(within(screen.getByRole("navigation", { name: "Fil d'Ariane" })).getByText("Tableau de bord"))
      .toHaveAttribute("aria-current", "page");
  });

  it("mène à l'administration des types d'identifiant depuis la navigation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/aide");

    // Act
    await utilisateur.click(await screen.findByRole("link", { name: "Types d'identifiant" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Types d'identifiant patient" })).toBeInTheDocument();
  });

  it("mène à l'administration des sites depuis la navigation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/aide");

    // Act
    await utilisateur.click(await screen.findByRole("link", { name: "Sites et lieux de stockage" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Sites et lieux de stockage" })).toBeInTheDocument();
  });

  it("mène aux organisations partenaires depuis la navigation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/aide");

    // Act
    await utilisateur.click(await screen.findByRole("link", { name: "Organisations partenaires" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Organisations partenaires" })).toBeInTheDocument();
  });

  it("mène à l'administration des catalogues depuis la navigation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/aide");

    // Act
    await utilisateur.click(await screen.findByRole("link", { name: "Catalogues et correspondances" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Catalogues et correspondances" })).toBeInTheDocument();
  });

  it.each([["Annuaire et second facteur", "Annuaire et second facteur"], ["Second facteur", "Second facteur d'authentification"]])(
    "mène à « %s » depuis la navigation (VM-06)", async (lien, titre) => {
      // Arrange
      const utilisateur = userEvent.setup();
      rendreRoute("/aide");

      // Act
      await utilisateur.click(await screen.findByRole("link", { name: lien }));

      // Assert
      expect(await screen.findByRole("heading", { level: 1, name: titre })).toBeInTheDocument();
    });

  it.each([["Contingents et cédules", "Contingents et cédules"], ["Cycles de menus", "Cycles de menus"]])(
    "mène à « %s » depuis le groupe Planification des repas (VF-07)", async (lien, titre) => {
      // Arrange
      const utilisateur = userEvent.setup();
      rendreRoute("/aide");

      // Act
      await utilisateur.click(await screen.findByRole("link", { name: lien }));

      // Assert
      expect(await screen.findByRole("heading", { level: 1, name: titre })).toBeInTheDocument();
      expect(screen.getByRole("navigation", { name: "Fil d'Ariane" })).toHaveTextContent("Planification des repas");
    });

  it("mène au catalogue des denrées depuis le groupe Approvisionnement (VF-02)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/aide");

    // Act
    await utilisateur.click(await screen.findByRole("link", { name: "Catalogue des denrées" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Catalogue des denrées" })).toBeInTheDocument();
    expect(screen.getByRole("navigation", { name: "Fil d'Ariane" })).toHaveTextContent("Approvisionnement");
  });

  it("mène à l'administration des accès depuis la navigation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/aide");

    // Act
    await utilisateur.click(await screen.findByRole("link", { name: "Utilisateurs et rôles" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Accès et rôles" })).toBeInTheDocument();
  });

  it("présente un chemin inconnu dans le gabarit, sans fil d'Ariane", async () => {
    // Act
    rendreRoute("/inconnue");

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Page introuvable" })).toBeInTheDocument();
    expect(screen.queryByRole("navigation", { name: "Fil d'Ariane" })).not.toBeInTheDocument();
    expect(await screen.findByRole("link", { name: "Retour au tableau de bord" })).toHaveAttribute("href", "/");
  });
});

/** Composant dont le rendu échoue, pour éprouver la frontière d'erreur de la route racine. */
function RenduEnEchec(): never {
  throw new Error("rendu impossible");
}

describe("frontière d'erreur de la route racine", () => {
  it("remplace un rendu en échec par la page d'erreur inattendue (MT-02 bis, CA-5)", async () => {
    // Arrange
    vi.spyOn(console, "error").mockImplementation(() => undefined);
    const routeur = createMemoryRouter([{ path: "/", element: <RenduEnEchec />, errorElement: routes[0]?.errorElement }]);

    // Act
    rendreAvecTraductions(<RouterProvider router={routeur} />);

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Une erreur inattendue s'est produite" })).toBeInTheDocument();
    expect(screen.queryByText("rendu impossible")).not.toBeInTheDocument();
  });
});

describe("console de la plateforme (MT-01 bis)", () => {
  it("mène un opérateur de la plateforme à la console, seules entrées de son menu (CA-1, MT-10 b)", async () => {
    // Act
    rendreRoute("/", { session: sessionPlateforme() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Tenants de la plateforme" }, { timeout: 5000 })).toBeInTheDocument();
    const navigation = screen.getByRole("navigation", { name: "Navigation principale" });
    expect(within(navigation).getAllByRole("link").map((lien) => lien.textContent)).toEqual(["Tenants de la plateforme",
      "Offres de la plateforme", "Facturation des tenants"]);
  });

  it("n'offre pas la console à un utilisateur de tenant (CA-5)", async () => {
    // Act
    rendreRoute("/");

    // Assert
    const navigation = await screen.findByRole("navigation", { name: "Navigation principale" }, { timeout: 5000 });
    await waitFor(() => { expect(within(navigation).getAllByRole("link").length).toBeGreaterThan(5); });
    expect(within(navigation).queryByRole("link", { name: "Tenants de la plateforme" })).not.toBeInTheDocument();
  });
});

