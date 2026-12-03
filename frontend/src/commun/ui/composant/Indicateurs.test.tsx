import { screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { rendreAvecTraductions } from "../../../test/rendu";
import { Indicateur, RangeeIndicateurs } from "./Indicateurs";

describe("Indicateurs", () => {
  it("annonce une valeur, un chargement et une indisponibilité en texte, dans une rangée nommée, sans violation", async () => {
    // Act
    const { container } = rendreAvecTraductions(
      <RangeeIndicateurs libelle="Indicateurs du site">
        <Indicateur libelle="Portions" valeur={1250} precision="aujourd'hui" />
        <Indicateur libelle="Pertes" valeur={undefined} precision="semaine" />
        <Indicateur libelle="Écarts" valeur={null} precision="mois" />
      </RangeeIndicateurs>);

    // Assert
    const cartes = within(screen.getByRole("list", { name: "Indicateurs du site" })).getAllByRole("listitem");
    expect(cartes.map((carte) => carte.querySelector("strong")?.textContent)).toEqual([new Intl.NumberFormat().format(1250), "…",
      "Non disponible"]);
    expect(await violations(container)).toEqual([]);
  });
});
