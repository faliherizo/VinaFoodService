import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { violations } from "../../../test/accessibilite";
import { rendreRoute } from "../../../test/rendu";
import type { LienNavigation } from "./NavigationPrincipale";

/** Petit écran simulé : `matchMedia` ne correspond jamais à la largeur de bureau. */
function petitEcran(): void {
  vi.stubGlobal("matchMedia", (requete: string) => ({ matches: false, media: requete }));
}

describe("NavigationPrincipale", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("refuse à la compilation un lien qui porte à la fois une permission et des permissions", () => {
    // Act
    // @ts-expect-error -- permission ET permissions : l'une exclut l'autre (VM-10).
    const invalide: LienNavigation = { chemin: "/x", libelle: "x", permission: "a.lire", permissions: ["b.lire"] };

    // Assert
    expect(invalide.chemin).toBe("/x");
  });

  it("ferme puis rouvre la navigation par le bouton Menu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/catalogues");
    const bouton = screen.getByRole("button", { name: "Menu" });

    // Act
    await utilisateur.click(bouton);

    // Assert
    expect(bouton).toHaveAttribute("aria-expanded", "false");
    expect(screen.queryByRole("navigation", { name: "Navigation principale" })).not.toBeInTheDocument();
    await utilisateur.click(bouton);
    expect(screen.getByRole("navigation", { name: "Navigation principale" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("replie un sous-menu sans toucher aux autres", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/acces");
    const navigation = screen.getByRole("navigation", { name: "Navigation principale" });
    const configuration = await within(navigation).findByRole("button", { name: "Configuration VinaFoodService" });

    // Act
    await utilisateur.click(configuration);

    // Assert
    expect(configuration).toHaveAttribute("aria-expanded", "false");
    expect(within(navigation).queryByRole("link", { name: "Catalogues et correspondances" })).not.toBeInTheDocument();
    expect((await within(navigation).findByRole("link", { name: "Utilisateurs et rôles" }))).toHaveAttribute("aria-current", "page");
  });

  it("est replié d'office sur un petit écran et se referme après une navigation", async () => {
    // Arrange
    petitEcran();
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/catalogues");
    const bouton = screen.getByRole("button", { name: "Menu" });
    expect(bouton).toHaveAttribute("aria-expanded", "false");
    await utilisateur.click(bouton);

    // Act
    await utilisateur.click(await screen.findByRole("link", { name: "Utilisateurs et rôles" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Accès et rôles" })).toBeInTheDocument();
    expect(bouton).toHaveAttribute("aria-expanded", "false");
  });
});
