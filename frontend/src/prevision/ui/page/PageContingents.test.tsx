import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { Contingent, Site } from "../../domaine/modele/Contingent";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { PrevisionMemoire } from "../../../test/PrevisionMemoire";
import { rendreRoute } from "../../../test/rendu";

const CHEMIN = "/planification/contingents";
const CAMP: Site = { id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", estActif: true };
const FERME: Site = { id: "s-ferme", code: "CAF-SUD", nom: "Cafétéria Sud", estActif: false };
const EQUIPE_A: Contingent = { id: "c-a", nom: "Équipe A", effectif: 120,
  cedules: [{ id: "k-1", siteId: "s-camp", joursPresents: 14, joursAbsents: 7, premiereArrivee: "2027-01-04" },
    { id: "k-2", siteId: "s-disparu", joursPresents: 10, joursAbsents: 4, premiereArrivee: "2027-02-01" }] };
const EQUIPE_B: Contingent = { id: "c-b", nom: "Équipe B", effectif: 40, cedules: [] };

function redacteur(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "prevision.ecrire"];
  return configuration;
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

describe("PageContingents", () => {
  it("liste les contingents avec leur effectif et leurs cédules par site", async () => {
    // Act
    const { container } = rendreRoute(CHEMIN, { prevision: new PrevisionMemoire([EQUIPE_B, EQUIPE_A], [CAMP]), configuration: redacteur() });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Contingents et cédules" })).toBeInTheDocument();
    const [, a, b] = within(await screen.findByRole("table")).getAllByRole("row");
    expect(a).toHaveTextContent("Équipe A120 travailleursCAMP-NORD — Camp Nord : 14-7, depuis le 4 janvier 2027s-disparu : 10-4, depuis le 1 février 2027");
    expect(b).toHaveTextContent("Équipe B40 travailleursAucune cédule");
    expect(await violations(container)).toEqual([]);
  });

  it("n'offre aucune écriture sans la permission d'écrire", async () => {
    // Act
    rendreRoute(CHEMIN, { prevision: new PrevisionMemoire([EQUIPE_A], [CAMP]) });

    // Assert
    expect(await screen.findByRole("cell", { name: "Équipe A" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nouveau contingent" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Ajouter une cédule à Équipe A" })).not.toBeInTheDocument();
    expect(screen.queryByRole("columnheader", { name: "Actions" })).not.toBeInTheDocument();
  });

  it("indique qu'aucun contingent n'est défini", async () => {
    // Act
    rendreRoute(CHEMIN);

    // Assert
    expect(await screen.findByText("Aucun contingent n'est défini pour votre organisation.")).toBeInTheDocument();
  });

  it("annonce un refus d'accès", async () => {
    // Act
    rendreRoute(CHEMIN, { prevision: new PrevisionMemoire([], [], new ErreurApi(403, "commun.securite.acces-refuse")) });

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("crée un contingent puis l'affiche", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau contingent" }));
    await utilisateur.type(within(modale()).getByLabelText("Nom"), "Équipe C");
    await utilisateur.type(within(modale()).getByLabelText("Effectif"), "85");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le contingent" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Équipe C" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("explique sous chaque champ ce qu'il faut corriger", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau contingent" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer le contingent" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Certaines valeurs sont invalides.");
    expect(within(modale()).getByLabelText("Nom")).toHaveAccessibleDescription(
      "De 2 à 150 caractères, unique dans votre organisation (ex. Équipe A). Saisissez un nom de 2 à 150 caractères.");
    expect(within(modale()).getByLabelText("Effectif")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("ajoute une cédule sur un site actif seulement", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { prevision: new PrevisionMemoire([EQUIPE_B], [CAMP, FERME]), configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une cédule à Équipe B" }));
    const site = within(modale()).getByLabelText("Site");
    expect(within(site).queryByRole("option", { name: "CAF-SUD — Cafétéria Sud" })).not.toBeInTheDocument();
    await utilisateur.selectOptions(site, "CAMP-NORD — Camp Nord");
    await utilisateur.type(within(modale()).getByLabelText("Jours présents"), "14");
    await utilisateur.type(within(modale()).getByLabelText("Jours absents"), "7");
    await utilisateur.type(within(modale()).getByLabelText("Première arrivée"), "2027-01-04");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la cédule" }));

    // Assert
    expect(await screen.findByRole("list", { name: "Cédules de Équipe B" })).toHaveTextContent("CAMP-NORD — Camp Nord : 14-7, depuis le 4 janvier 2027");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("nomme les champs refusés d'une cédule", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute(CHEMIN, { prevision: new PrevisionMemoire([EQUIPE_B], [CAMP]), configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une cédule à Équipe B" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer la cédule" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez un site actif de votre organisation.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Jours absents")).toHaveAccessibleDescription(
      "De 0 à 60 jours ; 0 signifie une présence continue. Saisissez un nombre entier de jours absents, de 0 à 60.");
    expect(within(modale()).getByLabelText("Première arrivée")).toHaveAccessibleDescription("Saisissez la date de première arrivée.");
    expect(await violations(container)).toEqual([]);
  });

  it("nomme le site par son identifiant tant que les sites ne sont pas lus, et n'en propose aucun", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const doublure = new PrevisionMemoire([EQUIPE_A], [CAMP]);
    doublure.listerSites = () => new Promise(() => undefined);
    rendreRoute(CHEMIN, { prevision: doublure, configuration: redacteur() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Ajouter une cédule à Équipe A" }));

    // Assert
    expect(screen.getByRole("list", { name: "Cédules de Équipe A" })).toHaveTextContent("s-camp : 14-7, depuis le 4 janvier 2027");
    expect(within(within(modale()).getByLabelText("Site")).getAllByRole("option")).toHaveLength(1);
  });

  it("ferme la modale sans rien enregistrer", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute(CHEMIN, { configuration: redacteur() });
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau contingent" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
