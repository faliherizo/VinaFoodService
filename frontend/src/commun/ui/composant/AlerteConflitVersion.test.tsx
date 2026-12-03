import { screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { violations } from "../../../test/accessibilite";
import { rendreAvecTraductions } from "../../../test/rendu";
import { AlerteConflitVersion } from "./AlerteConflitVersion";

describe("AlerteConflitVersion", () => {
  it("nomme l'auteur et l'heure de la version courante, sans violation (EF-03)", async () => {
    // Act
    const { container } = rendreAvecTraductions(<AlerteConflitVersion conflit={{ auteur: "Dre Alice Tremblay",
      modifieLe: "2026-11-27T14:03:00Z" }} enRechargement={false} onRecharger={vi.fn()} />);

    // Assert
    expect(screen.getByRole("alert")).toHaveTextContent(/Dre Alice Tremblay a enregistré une autre version le 27 novembre 2026/);
    expect(await violations(container)).toEqual([]);
  });

  it("nomme l'auteur sans heure si l'instant reçu est illisible, sans lever d'erreur", () => {
    // Act
    rendreAvecTraductions(<AlerteConflitVersion conflit={{ auteur: "Dre Alice Tremblay", modifieLe: "pas une date" }}
      enRechargement={false} onRecharger={vi.fn()} />);

    // Assert
    expect(screen.getByRole("alert")).toHaveTextContent("Dre Alice Tremblay a enregistré une autre version.");
  });

  it("désactive le rechargement pendant qu'il est en cours", () => {
    // Act
    rendreAvecTraductions(<AlerteConflitVersion conflit={{ auteur: "Dre Alice Tremblay", modifieLe: "2026-11-27T14:03:00Z" }}
      enRechargement onRecharger={vi.fn()} />);

    // Assert
    expect(screen.getByRole("button", { name: "Recharger la version courante" })).toBeDisabled();
  });
});
