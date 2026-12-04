import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { rendreAvecTraductions } from "../../../test/rendu";
import { Onglets } from "./Onglets";

function Banc() {
  const [actif, setActif] = useState(0);
  return (
    <Onglets libelle="Sections" actif={actif} onChanger={setActif} onglets={[
      { cle: "a", libelle: "Premier", contenu: <p>Contenu premier</p> },
      { cle: "b", libelle: "Deuxième", contenu: <p>Contenu deuxième</p> },
      { cle: "c", libelle: "Troisième", contenu: <p>Contenu troisième</p> },
    ]} />
  );
}

describe("Onglets", () => {
  it("n'expose que l'onglet actif dans l'ordre de tabulation et son seul panneau", async () => {
    // Act
    const { container } = rendreAvecTraductions(<Banc />);

    // Assert
    expect(screen.getByRole("tab", { name: "Premier" })).toHaveAttribute("tabindex", "0");
    expect(screen.getByRole("tab", { name: "Deuxième" })).toHaveAttribute("tabindex", "-1");
    expect(screen.getByRole("tabpanel", { name: "Premier" })).toHaveTextContent("Contenu premier");
    expect(screen.queryByText("Contenu deuxième")).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it.each([
    ["{ArrowRight}", "Deuxième"],
    ["{ArrowLeft}", "Troisième"],
    ["{End}", "Troisième"],
  ])("la touche %s déplace le focus et la sélection", async (touche, attendu) => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreAvecTraductions(<Banc />);
    screen.getByRole("tab", { name: "Premier" }).focus();

    // Act
    await utilisateur.keyboard(touche);

    // Assert
    expect(screen.getByRole("tab", { name: attendu })).toHaveFocus();
    expect(screen.getByRole("tab", { name: attendu })).toHaveAttribute("aria-selected", "true");
  });

  it("Début revient au premier onglet", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreAvecTraductions(<Banc />);
    await utilisateur.click(screen.getByRole("tab", { name: "Troisième" }));

    // Act
    await utilisateur.keyboard("{Home}");

    // Assert
    expect(screen.getByRole("tab", { name: "Premier" })).toHaveFocus();
    expect(screen.getByText("Contenu premier")).toBeInTheDocument();
  });

  it("une autre touche ne change rien", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreAvecTraductions(<Banc />);
    screen.getByRole("tab", { name: "Premier" }).focus();

    // Act
    await utilisateur.keyboard("{ArrowDown}");

    // Assert
    expect(screen.getByRole("tab", { name: "Premier" })).toHaveAttribute("aria-selected", "true");
  });
});
