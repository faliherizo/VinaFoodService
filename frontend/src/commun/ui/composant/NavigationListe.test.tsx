import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { rendreAvecTraductions } from "../../../test/rendu";
import { NavigationListe } from "./NavigationListe";
import { useListePaginee } from "./useListePaginee";

const INSTALLATIONS = Array.from({ length: 23 }, (_, rang) => `INST-${String(rang).padStart(2, "0")}`).concat(["Cafétéria de Hull"]);

function Liste({ elements }: { readonly elements: readonly string[] }) {
  const liste = useListePaginee(elements, (element) => element);
  return (
    <NavigationListe liste={liste} total={elements.length}>
      <ul aria-label="Installations">{liste.visibles.map((element) => <li key={element}>{element}</li>)}</ul>
    </NavigationListe>
  );
}

describe("NavigationListe", () => {
  it("affiche dix éléments par page et navigue entre les pages", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreAvecTraductions(<Liste elements={INSTALLATIONS} />);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(within(screen.getByRole("list", { name: "Installations" })).getAllByRole("listitem")[0]).toHaveTextContent("INST-10");
    expect(screen.getByText("Page 2 sur 3")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("filtre sans égard aux accents et revient à la première page", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreAvecTraductions(<Liste elements={INSTALLATIONS} />);
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Act
    await utilisateur.type(screen.getByRole("searchbox", { name: "Filtrer la liste" }), "cafeteria");

    // Assert
    expect(screen.getAllByRole("listitem").map((element) => element.textContent)).toEqual(["Cafétéria de Hull"]);
    expect(screen.queryByRole("navigation", { name: "Pagination" })).not.toBeInTheDocument();
  });

  it("annonce un filtre sans résultat", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreAvecTraductions(<Liste elements={INSTALLATIONS} />);

    // Act
    await utilisateur.type(screen.getByRole("searchbox", { name: "Filtrer la liste" }), "zzz");

    // Assert
    expect(screen.getByText("Aucun élément ne correspond au filtre.")).toBeInTheDocument();
  });

  it("n'ajoute ni filtre ni pagination à une liste de dix éléments au plus", () => {
    // Act
    rendreAvecTraductions(<Liste elements={INSTALLATIONS.slice(0, 10)} />);

    // Assert
    expect(screen.getAllByRole("listitem")).toHaveLength(10);
    expect(screen.queryByRole("searchbox")).not.toBeInTheDocument();
    expect(screen.queryByRole("navigation", { name: "Pagination" })).not.toBeInTheDocument();
  });
});
