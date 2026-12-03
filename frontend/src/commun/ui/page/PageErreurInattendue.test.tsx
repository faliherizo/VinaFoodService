import { screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { rendreAvecTraductions } from "../../../test/rendu";
import { PageErreurInattendue } from "./PageErreurInattendue";

describe("PageErreurInattendue", () => {
  it("présente une page accessible, sans détail technique, avec un retour à l'accueil", async () => {
    // Act
    const { container } = rendreAvecTraductions(<PageErreurInattendue />);

    // Assert
    expect(screen.getByRole("heading", { level: 1, name: "Une erreur inattendue s'est produite" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Revenir au tableau de bord" })).toHaveAttribute("href", "/");
    expect(await violations(container)).toEqual([]);
  });
});
