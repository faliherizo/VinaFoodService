import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { violations } from "../../../test/accessibilite";
import { rendreAvecTraductions } from "../../../test/rendu";
import { Pagination } from "./Pagination";

describe("Pagination", () => {
  it("annonce la position et désactive la page précédente sur la première page, sans violation", async () => {
    // Act
    const { container } = rendreAvecTraductions(<Pagination page={1} totalPages={3} onChanger={vi.fn()} />);

    // Assert
    expect(screen.getByText("Page 1 sur 3")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Page précédente" })).toBeDisabled();
    expect(await violations(container)).toEqual([]);
  });

  it("change de page dans les deux sens", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const onChanger = vi.fn();
    rendreAvecTraductions(<Pagination page={2} totalPages={3} onChanger={onChanger} />);

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(onChanger).toHaveBeenCalledWith(3);
    await utilisateur.click(screen.getByRole("button", { name: "Page précédente" }));
    expect(onChanger).toHaveBeenLastCalledWith(1);
  });

  it("présente une page sur une liste vide et bloque la page suivante", () => {
    // Act
    rendreAvecTraductions(<Pagination page={1} totalPages={0} onChanger={vi.fn()} />);

    // Assert
    expect(screen.getByText("Page 1 sur 1")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Page suivante" })).toBeDisabled();
  });
});
