import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { alerteDoublure, PilotageMemoire, refusParChamp, type DonneesPilotage } from "../../../test/PilotageMemoire";
import { rendreRoute } from "../../../test/rendu";

const ALERTES = [
  alerteDoublure(),
  alerteDoublure({ cle: "SURPLUS:SURPLUS:s-1:2026-12-05", type: "SURPLUS", gravite: "AVERTISSEMENT", etat: "VUE", nomObjet: "Pâté chinois",
    objetId: "s-1", siteId: "s-caf", nomSite: "Cafétéria", echeance: null, facteurs: [], ecran: "REGISTRE_SURPLUS" }),
  alerteDoublure({ cle: "ECART:PERTES:x:2026-12-05", type: "ECART", etat: "TRAITEE", nomObjet: "Pertes de la semaine", ecran: "RAPPORTS_PERTES" }),
];

function rendre(chemin: string, donnees: DonneesPilotage = {}) {
  const pilotage = new PilotageMemoire({ alertes: ALERTES, ...donnees });
  return { ...rendreRoute(chemin, { pilotage }), pilotage };
}

describe("PageAlertes", () => {
  it("liste les alertes actives avec leur genre, objet, site, date et état, sans violation", async () => {
    // Act
    const { container, pilotage } = rendre("/alertes");

    // Assert
    const tableau = await screen.findByRole("table", { name: "Alertes de la page, de la plus grave à la moins grave" });
    expect(within(tableau).getAllByRole("row")).toHaveLength(3);
    expect(within(tableau).getByRole("rowheader", { name: "Critique · Date limite" })).toBeInTheDocument();
    expect(within(tableau).getByRole("cell", { name: "4 décembre 2026" })).toBeInTheDocument();
    expect(within(tableau).getByText("Aujourd'hui")).toBeInTheDocument();
    expect(screen.getByText("2 alertes")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Voir l'alerte Farine tout usage" })).toHaveAttribute("href", "/site/inventaire?site=s-camp");
    expect(screen.getByRole("link", { name: "Voir l'alerte Pâté chinois" }))
      .toHaveAttribute("href", "/site/registres?registre=surplus&siteId=s-caf");
    expect(screen.queryByRole("button", { name: "Marquer vue Pâté chinois" })).not.toBeInTheDocument();
    expect(pilotage.demandesAlertes[0]).toEqual({ filtres: { siteId: "", type: "", gravite: "", etat: "" }, page: 1, taille: 20 });
    expect(await violations(container)).toEqual([]);
  });

  it("explique une alerte par ses facteurs", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("/alertes");

    // Act
    await utilisateur.click(await screen.findByText("Pourquoi"));

    // Assert
    expect(screen.getByText("Péremption")).toBeVisible();
    expect(screen.getByText("-1")).toBeVisible();
    expect(screen.getByText("KG")).toBeVisible();
  });

  it("filtre par état et garde le filtre dans l'adresse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre("/alertes");
    await screen.findByRole("table");

    // Act
    await utilisateur.selectOptions(screen.getByLabelText("État"), "Traitée");

    // Assert
    expect(await screen.findByRole("rowheader", { name: "Critique · Écart" })).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("?etat=TRAITEE");
    expect(screen.getByText("1 alerte")).toBeInTheDocument();
  });

  it("filtre par site, genre et gravité", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre("/alertes");
    await screen.findByRole("table");
    await utilisateur.selectOptions(screen.getByLabelText("Site"), "Cafétéria");
    await utilisateur.selectOptions(screen.getByLabelText("Genre"), "Surplus");

    // Act
    await utilisateur.selectOptions(screen.getByLabelText("Gravité"), "Avertissement");

    // Assert
    expect(await screen.findByText("1 alerte")).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("?site=s-caf&type=SURPLUS&gravite=AVERTISSEMENT");
  });

  it("lit les filtres de l'adresse et annonce une liste vide", async () => {
    // Act
    const { pilotage } = rendre("/alertes?site=s-caf&type=DATE_LIMITE&gravite=CRITIQUE&page=1");

    // Assert
    expect(await screen.findByText("Aucune alerte")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
    expect(pilotage.demandesAlertes[0]?.filtres).toEqual({ siteId: "s-caf", type: "DATE_LIMITE", gravite: "CRITIQUE", etat: "" });
  });

  it("marque une alerte vue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre("/alertes");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Marquer vue Farine tout usage" }));

    // Assert
    await waitFor(() => { expect(pilotage.accuses).toEqual([{ cle: ALERTES[0]?.cle, siteId: "s-camp", etat: "VUE", motif: "" }]); });
  });

  it("traite une alerte avec son motif dans une modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage } = rendre("/alertes");
    await utilisateur.click(await screen.findByRole("button", { name: "Traiter Pâté chinois" }));
    const modale = screen.getByRole("dialog", { name: "Traiter l'alerte" });
    await utilisateur.type(within(modale).getByLabelText("Motif du traitement"), "Servi au souper");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Marquer traitée" }));

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(pilotage.accuses).toEqual([{ cle: ALERTES[1]?.cle, siteId: "s-caf", etat: "TRAITEE", motif: "Servi au souper" }]);
  });

  it("relie au motif le refus du serveur, sans violation dans la modale", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre("/alertes", { refusAccuse: refusParChamp("motif", "pilotage.alerte.motif-requis") });
    await utilisateur.click(await screen.findByRole("button", { name: "Traiter Farine tout usage" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Marquer traitée" }));

    // Assert
    expect(await screen.findByText("Indiquez ce qui a été fait pour traiter l'alerte.")).toBeInTheDocument();
    expect(screen.getByLabelText("Motif du traitement")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un refus général du traitement et une source indisponible", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre("/alertes", { refusAccuse: new ErreurApi(404, "pilotage.alerte.introuvable"), indisponibles: ["SURPLUS"] });
    await utilisateur.click(await screen.findByRole("button", { name: "Traiter Farine tout usage" }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Marquer traitée" }));

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toHaveTextContent("Cette alerte n'est plus active");
    expect(screen.getByText(/Une source d'alertes est indisponible/u)).toBeInTheDocument();
  });

  it("change de page", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const nombreuses = Array.from({ length: 25 }, (_, rang) => alerteDoublure({ cle: `c-${String(rang)}`, nomObjet: `Denrée ${String(rang)}` }));
    const { pilotage } = rendre("/alertes", { alertes: nombreuses });
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("link", { name: "Voir l'alerte Denrée 24" })).toBeInTheDocument();
    expect(pilotage.demandesAlertes.at(-1)?.page).toBe(2);
  });

  it("annonce une lecture échouée et parle anglais", async () => {
    // Act
    rendreRoute("/alertes", { langue: "en-CA", pilotage: new PilotageMemoire({ panneAlertes: new ErreurApi(500, "commun.erreur-interne") }) });

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.getByRole("heading", { level: 1, name: "Alerts" })).toBeInTheDocument();
  });
});
