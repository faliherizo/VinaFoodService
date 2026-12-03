import { describe, expect, it } from "vitest";
import type { Disposition } from "../modele/Retention";
import { approbationDe } from "./approbation";

const approuvee: Disposition = { id: "d", categorie: "EVENEMENTS_SECURITE", famille: "SECURITE", demandeePar: "a", demandeeLe: "2026-11-19",
  approuveePar: "b", approuveeLe: "2026-11-20", volume: 3 };

describe("approbationDe", () => {
  it("rend l'approbation complète d'une demande approuvée", () => {
    // Act
    const approbation = approbationDe(approuvee);

    // Assert
    expect(approbation).toEqual({ par: "b", le: "2026-11-20", volume: 3 });
  });

  it.each([
    ["sans approbateur", { approuveePar: null }],
    ["sans date", { approuveeLe: null }],
    ["sans volume", { volume: null }],
  ])("ne rend rien pour une demande %s", (_cas, manque) => {
    // Act
    const approbation = approbationDe({ ...approuvee, ...manque });

    // Assert
    expect(approbation).toBeNull();
  });
});
