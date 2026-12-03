import { screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { ConfigurationMemoire } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";

describe("menus et tableau de bord adaptés au rôle (MT-06 a)", () => {
  it("ne propose que les liens sans permission (tableau de bord, aide, second facteur du compte) tant que la session est indisponible", async () => {
    // Arrange
    const configuration = new ConfigurationMemoire();
    configuration.lireSession = () => Promise.reject(new Error("panne"));

    // Act
    rendreRoute("/", { configuration });

    // Assert
    const navigation = screen.getByRole("navigation", { name: "Navigation principale" });
    expect(await within(navigation).findByRole("link", { name: "Tableau de bord" })).toBeInTheDocument();
    expect(within(navigation).getAllByRole("link").map((lien) => lien.textContent)).toEqual(["Tableau de bord", "Aide", "Second facteur"]);
  });
});
