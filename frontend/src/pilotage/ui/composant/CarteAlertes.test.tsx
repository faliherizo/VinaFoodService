import { screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { alerteDoublure, PilotageMemoire, type DonneesPilotage } from "../../../test/PilotageMemoire";
import { rendreRoute } from "../../../test/rendu";

function rendre(donnees: DonneesPilotage) {
  const pilotage = new PilotageMemoire(donnees);
  return { ...rendreRoute("/", { pilotage }), pilotage };
}

describe("CarteAlertes", () => {
  it("montre au tableau de bord les quatre alertes les plus graves, chacune lue d'une traite, sans violation", async () => {
    // Arrange
    const alertes = Array.from({ length: 6 }, (_, rang) => alerteDoublure({ cle: `c-${String(rang)}`, nomObjet: `Denrée ${String(rang)}` }));

    // Act
    const { container, pilotage } = rendre({ alertes });

    // Assert
    const carte = await screen.findByRole("region", { name: "Alertes" });
    expect(await within(carte).findAllByRole("listitem")).toHaveLength(4);
    expect(within(carte).getByText("Critique : Denrée 0, date limite, Camp Lac-Vert.")).toBeInTheDocument();
    expect(within(carte).getByRole("link", { name: "Voir l'alerte Denrée 0" })).toHaveAttribute("href", "/site/inventaire?site=s-camp");
    expect(within(carte).getByRole("link", { name: "Toutes les alertes (6)" })).toHaveAttribute("href", "/alertes");
    expect(pilotage.demandesAlertes).toContainEqual({ filtres: { siteId: "", type: "", gravite: "", etat: "" }, page: 1, taille: 4 });
    expect(await violations(container)).toEqual([]);
  });

  it("dit qu'aucune alerte n'est active", async () => {
    // Act
    rendre({ alertes: [] });

    // Assert
    expect(await within(await screen.findByRole("region", { name: "Alertes" })).findByText("Aucune alerte")).toBeInTheDocument();
  });

  it("disparaît sans site où une alerte est lisible", async () => {
    // Act
    rendre({ alertes: [], sitesAlertes: [] });

    // Assert
    expect(await screen.findByRole("tab", { name: "Gestionnaire" })).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Alertes" })).not.toBeInTheDocument();
  });

  it("annonce une lecture échouée sans éteindre le tableau", async () => {
    // Act
    rendre({ panneAlertes: new ErreurApi(500, "commun.erreur-interne") });

    // Assert
    expect(await within(screen.getByRole("region", { name: "Alertes" })).findByRole("alert")).toBeInTheDocument();
    expect(await screen.findByRole("tab", { name: "Gestionnaire" })).toBeInTheDocument();
  });
});
