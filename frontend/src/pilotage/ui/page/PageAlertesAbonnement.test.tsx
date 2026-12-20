import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { avisDoublure, PilotageMemoire, type DonneesPilotage } from "../../../test/PilotageMemoire";
import { rendreRoute } from "../../../test/rendu";

function rendre(donnees: DonneesPilotage = {}) {
  const pilotage = new PilotageMemoire({ avis: [avisDoublure(), avisDoublure({ id: "a-2", type: "SURPLUS", lu: true })], ...donnees });
  return { ...rendreRoute("/alertes", { pilotage }), pilotage };
}

describe("PageAlertes — abonnement et avis (VF-50)", () => {
  it("liste mes avis, non lus en premier plan, avec le lien vers les alertes filtrées, sans violation", async () => {
    // Act
    const { container } = rendre();

    // Assert
    const section = await screen.findByRole("region", { name: "Mes avis" });
    expect(await within(section).findByText("1 avis non lu")).toBeInTheDocument();
    expect(within(section).getAllByRole("link", { name: "Voir les alertes" })[0]).toHaveAttribute("href", "/alertes?site=s-camp&type=DATE_LIMITE");
    expect(within(section).getByText(/^Date limite, Camp Lac-Vert, avisé le/u).tagName).toBe("STRONG");
    expect(within(section).getByText("Lu")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("marque un avis lu", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre();
    const section = await screen.findByRole("region", { name: "Mes avis" });

    // Act
    await utilisateur.click(await within(section).findByRole("button", { name: "Marquer comme lu" }));

    // Assert
    expect(await within(section).findByText("Aucun avis non lu")).toBeInTheDocument();
    expect(pilotage.lus.has("a-1")).toBe(true);
  });

  it("pagine mes avis", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const avis = Array.from({ length: 12 }, (_, rang) => avisDoublure({ id: `a-${String(rang)}` }));
    const { pilotage } = rendre({ avis });
    const section = await screen.findByRole("region", { name: "Mes avis" });

    // Act
    await utilisateur.click(await within(section).findByRole("button", { name: /suivante/iu }));

    // Assert
    await waitFor(() => { expect(pilotage.demandesAvis.at(-1)).toEqual({ page: 2, taille: 10 }); });
  });

  it("écrit un avis dont le site n'a plus de nom", async () => {
    // Act
    rendre({ avis: [avisDoublure({ nomSite: null })] });

    // Assert
    const section = await screen.findByRole("region", { name: "Mes avis" });
    expect(await within(section).findByText(/^Date limite, , avisé le/u)).toBeInTheDocument();
  });

  it("annonce une panne de lecture de mon abonnement", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ panneAbonnements: new Error("panne") });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "M'abonner" }));

    // Assert
    expect(await within(await screen.findByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });

  it("annonce une panne de lecture des avis", async () => {
    // Act
    rendre({ panneAvis: new Error("panne") });

    // Assert
    const section = await screen.findByRole("region", { name: "Mes avis" });
    expect(await within(section).findByRole("alert")).toBeInTheDocument();
  });

  it("s'abonne sur tous mes sites et site par site, dans une modale sans violation", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container, pilotage } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "M'abonner" }));
    const modale = await screen.findByRole("dialog", { name: "M'abonner aux alertes" });
    const tous = within(modale).getByRole("group", { name: "Tous mes sites" });
    const camp = within(modale).getByRole("group", { name: "Camp Lac-Vert" });
    expect(within(tous).getAllByRole("checkbox").map((cas) => cas.parentElement?.textContent)).toEqual(["Date limite", "Surplus", "Budget"]);
    expect(within(camp).getByRole("checkbox", { name: "Date limite" })).toBeChecked();
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(within(tous).getByRole("checkbox", { name: "Budget" }));
    await utilisateur.click(within(camp).getByRole("checkbox", { name: "Date limite" }));

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer l'abonnement" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(pilotage.abonnements).toEqual([[{ siteId: null, type: "BUDGET" }]]);
  });

  it("garde la modale ouverte et annonce un refus", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ refusAbonnement: new ErreurApi(404, "pilotage.site.introuvable") });
    await utilisateur.click(await screen.findByRole("button", { name: "M'abonner" }));
    const modale = await screen.findByRole("dialog");

    // Act
    await utilisateur.click(await within(modale).findByRole("button", { name: "Enregistrer l'abonnement" }));

    // Assert
    expect(await within(modale).findByRole("alert")).toBeInTheDocument();
  });

  it("explique qu'aucun site n'a d'alertes à suivre, puis ferme la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ mesAbonnements: { cibles: [], sites: [] } });
    await utilisateur.click(await screen.findByRole("button", { name: "M'abonner" }));
    const modale = await screen.findByRole("dialog");
    expect(await within(modale).findByText("Aucun site de votre portée n'a d'alertes à suivre.")).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
  });
});
