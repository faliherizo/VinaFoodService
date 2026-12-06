import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { violations } from "../../../test/accessibilite";
import { rendreAvecTraductions } from "../../../test/rendu";
import { OngletsControles, type OngletControle } from "./OngletsControles";

const ONGLETS: readonly OngletControle[] = [{ cle: "a", libelle: "Congélation", indisponible: true }, { cle: "b", libelle: "Surplus" },
  { cle: "c", libelle: "Pertes" }];

function rendre(actif: string, onglets: readonly OngletControle[] = ONGLETS) {
  const onChoisir = vi.fn<(cle: string) => void>();
  const rendu = rendreAvecTraductions(
    <OngletsControles libelle="Registres" onglets={onglets} actif={actif} onChoisir={onChoisir}><p>Contenu</p></OngletsControles>);
  return { ...rendu, onChoisir };
}

describe("OngletsControles", () => {
  it("annonce l'onglet indisponible, rattache le panneau à l'onglet actif et retombe sur le premier si l'actif est inconnu", async () => {
    // Act
    const { container } = rendre("inconnu");

    // Assert
    expect(screen.getByRole("tab", { name: "Congélation" })).toHaveAttribute("aria-disabled", "true");
    expect(screen.getByRole("tab", { name: "Congélation" })).toHaveAttribute("tabindex", "0");
    expect(screen.getByRole("tabpanel", { name: "Congélation" })).toHaveTextContent("Contenu");
    expect(await violations(container)).toEqual([]);
  });

  it.each([
    ["b", "{ArrowRight}", "c"],
    ["c", "{ArrowRight}", "b"],
    ["b", "{ArrowLeft}", "c"],
    ["c", "{ArrowLeft}", "b"],
    ["c", "{Home}", "b"],
    ["b", "{End}", "c"],
  ])("depuis %s, la touche %s choisit %s en sautant l'indisponible", async (actif, touche, attendu) => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { onChoisir } = rendre(actif);
    screen.getByRole("tab", { selected: true }).focus();

    // Act
    await utilisateur.keyboard(touche);

    // Assert
    expect(onChoisir).toHaveBeenCalledWith(attendu);
  });

  it("ignore les autres touches, le clic sur l'onglet indisponible et les flèches sans onglet disponible", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { onChoisir } = rendre("a", [{ cle: "a", libelle: "Congélation", indisponible: true }]);
    screen.getByRole("tab", { name: "Congélation" }).focus();
    await utilisateur.keyboard("{Enter}");
    await utilisateur.keyboard("{ArrowRight}");

    // Act
    await utilisateur.click(screen.getByRole("tab", { name: "Congélation" }));

    // Assert
    expect(onChoisir).not.toHaveBeenCalled();
  });

  it("choisit un onglet disponible au clic", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { onChoisir } = rendre("b");

    // Act
    await utilisateur.click(screen.getByRole("tab", { name: "Pertes" }));

    // Assert
    expect(onChoisir).toHaveBeenCalledWith("c");
  });
});
