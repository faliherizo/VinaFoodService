import { screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { rendreAvecTraductions } from "../../../test/rendu";
import { ErreursRestantes } from "./ErreurDeChamp";

const AUCUN_CHAMP = () => false;

describe("ErreursRestantes", () => {
  it("annonce une erreur inattendue qui ne vient pas de l'API", () => {
    // Act
    rendreAvecTraductions(<ErreursRestantes erreur={new Error("réseau")} champs={AUCUN_CHAMP} />);

    // Assert
    expect(screen.getByRole("alert")).toHaveTextContent("Une erreur inattendue s'est produite. Réessayez plus tard.");
  });

  it("annonce le refus général d'une erreur d'API sans champ", () => {
    // Act
    rendreAvecTraductions(<ErreursRestantes erreur={new ErreurApi(409, "finance.transfert.transition-invalide")} champs={AUCUN_CHAMP} />);

    // Assert
    expect(screen.getByRole("alert")).toHaveTextContent("Ce transfert n'est plus dans un état qui permet cette action");
  });

  it("ne dit rien quand chaque champ refusé est visible", () => {
    // Arrange
    const erreur = new ErreurApi(400, "commun.validation.invalide", [{ champ: "motif", code: "finance.transfert.motif-invalide" }]);

    // Act
    rendreAvecTraductions(<ErreursRestantes erreur={erreur} champs={(champ) => champ === "motif"} />);

    // Assert
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("ne dit rien sans erreur", () => {
    // Act
    rendreAvecTraductions(<ErreursRestantes erreur={null} champs={AUCUN_CHAMP} />);

    // Assert
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });
});
