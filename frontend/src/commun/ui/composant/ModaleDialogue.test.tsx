import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { rendreAvecTraductions } from "../../../test/rendu";
import { ModaleDialogue } from "./ModaleDialogue";

describe("ModaleDialogue", () => {
  it("s'ouvre en modale au montage et le reste après un nouveau rendu", () => {
    // Arrange
    const { rerender } = rendreAvecTraductions(<ModaleDialogue titre="Titre" onFermer={vi.fn()}>A</ModaleDialogue>);

    // Act
    rerender(<ModaleDialogue titre="Titre" onFermer={vi.fn()}>B</ModaleDialogue>);

    // Assert
    expect(screen.getByRole("dialog", { name: "Titre" })).toHaveAttribute("open");
  });

  it("demande sa fermeture quand le dialogue se ferme (Échap)", async () => {
    // Arrange
    const onFermer = vi.fn();
    rendreAvecTraductions(<ModaleDialogue titre="Titre" onFermer={onFermer}>A</ModaleDialogue>);

    // Act
    await userEvent.setup().click(screen.getByRole("button", { name: "Fermer" }));

    // Assert
    expect(onFermer).toHaveBeenCalledOnce();
  });
});
