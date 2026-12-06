import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { rendreAvecTraductions } from "../../../test/rendu";
import { Onglets } from "./Onglets";

const ONGLETS = [{ cle: "a", libelle: "Premier", contenu: <p>Contenu A</p> }, { cle: "b", libelle: "Deuxième", contenu: <p>Contenu B</p> },
  { cle: "c", libelle: "Troisième", contenu: <p>Contenu C</p> }];

describe("Onglets", () => {
  it.each([
    ["{ArrowRight}", "Deuxième", "Contenu B"],
    ["{ArrowLeft}", "Troisième", "Contenu C"],
    ["{End}", "Troisième", "Contenu C"],
  ])("déplace le focus et la sélection avec %s", async (touche, onglet, contenu) => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreAvecTraductions(<Onglets libelle="Vues" onglets={ONGLETS} />);
    await utilisateur.click(screen.getByRole("tab", { name: "Premier" }));

    // Act
    await utilisateur.keyboard(touche);

    // Assert
    expect(screen.getByRole("tab", { name: onglet })).toHaveFocus();
    expect(screen.getByRole("tab", { name: onglet })).toHaveAttribute("aria-selected", "true");
    expect(screen.getByRole("tabpanel")).toHaveTextContent(contenu);
  });

  it("revient au premier onglet avec Début et ignore les autres touches", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreAvecTraductions(<Onglets libelle="Vues" onglets={ONGLETS} />);
    await utilisateur.click(screen.getByRole("tab", { name: "Troisième" }));
    await utilisateur.keyboard("{Home}");

    // Act
    await utilisateur.keyboard("a");

    // Assert
    expect(screen.getByRole("tab", { name: "Premier" })).toHaveFocus();
    expect(screen.getByRole("tab", { name: "Premier" })).toHaveAttribute("tabindex", "0");
    expect(screen.getByRole("tab", { name: "Troisième" })).toHaveAttribute("tabindex", "-1");
  });
});
