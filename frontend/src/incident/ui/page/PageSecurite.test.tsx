import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import type { EvenementSecurite } from "../../domaine/modele/Incident";
import { violations } from "../../../test/accessibilite";
import { IncidentMemoire } from "../../../test/IncidentMemoire";
import { rendreRoute } from "../../../test/rendu";

export const evenement = (rang: number, statut: "OUVERT" | "CLOS" = "OUVERT"): EvenementSecurite => ({ id: `e-${String(rang)}`,
  nature: "ACCES_ANORMAL", acteurEnCause: `acteur-${String(rang)}`, signaleLe: "2026-11-12T21:00:00Z", statut, facteurs: null, rapport: null,
  closLe: null, rubriques: { renseignementsVises: "Identifiants de 4 dossiers", circonstances: "Accès répétés", periodeDebut: "2026-11-12T20:00:00Z",
    periodeFin: "2026-11-12T21:00:00Z", priseConnaissance: "2026-11-12T21:00:00Z", personnesConcernees: rang, personnesAuQuebec: rang,
    mesures: "Signalement immédiat" } });

describe("PageSecurite", () => {
  it("affiche les règles de la plateforme et le registre paginé (ST-12 a)", async () => {
    // Arrange
    const incident = new IncidentMemoire();
    incident.evenements = Array.from({ length: 21 }, (_valeur, indice) => evenement(21 - indice));
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/securite", { incident });
    await screen.findByRole("table", { name: "Événements de sécurité, du plus récent au plus ancien" }, { timeout: 5000 });
    expect(screen.getByText("Règles de la plateforme : fixez les vôtres selon la politique de votre organisation.")).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "acteur-1" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("présente les deux règles avec leurs bornes mises en forme (VF-76)", async () => {
    // Act
    rendreRoute("/administration/securite", { incident: new IncidentMemoire() });

    // Assert
    expect(await screen.findByRole("group", { name: "Échecs d'authentification d'un même compte" }, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.getAllByText("Période glissante de 1 à 1 440 minutes.")).toHaveLength(2);
  });

  it("signale chaque champ hors bornes sans remplacer les règles (VF-76)", async () => {
    // Arrange
    const incident = new IncidentMemoire();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/securite", { incident });
    const echecs = await screen.findByLabelText("Nombre d'échecs", {}, { timeout: 5000 });
    const fenetreExports = screen.getByLabelText("Fenêtre des exports (minutes)");
    await utilisateur.clear(echecs);
    await utilisateur.clear(fenetreExports);
    await utilisateur.type(fenetreExports, "2000");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les règles" }));

    // Assert
    expect(await screen.findByText("Indiquez un seuil de 1 à 1 000.")).toBeInTheDocument();
    expect(screen.getByText("Indiquez une fenêtre de 1 à 1 440 minutes.")).toBeInTheDocument();
    expect(echecs).toHaveAttribute("aria-invalid", "true");
    expect(incident.seuilsFixes.version).toBe(0);
    expect(await violations(container)).toEqual([]);
  });

  it("remplace les deux règles du tenant sur la version lue (VF-76)", async () => {
    // Arrange
    const incident = new IncidentMemoire();
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/securite", { incident });
    const echecs = await screen.findByLabelText("Nombre d'échecs", {}, { timeout: 5000 });
    const fenetreExports = screen.getByLabelText("Fenêtre des exports (minutes)");
    await utilisateur.clear(echecs);
    await utilisateur.type(echecs, "5");
    await utilisateur.clear(fenetreExports);
    await utilisateur.type(fenetreExports, "120");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les règles" }));

    // Assert
    expect(await screen.findByText("Règles enregistrées.")).toBeInTheDocument();
    expect(incident.seuilsFixes).toMatchObject({ echecsAuthentification: { seuil: 5, fenetreMinutes: 15 },
      exports: { seuil: 20, fenetreMinutes: 120 }, version: 1, estParDefaut: false });
    expect(await screen.findByText("Règles propres à votre organisation.")).toBeInTheDocument();
  });

  it("annonce qu'une autre personne a remplacé les règles entre-temps", async () => {
    // Arrange
    const incident = new IncidentMemoire();
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/securite", { incident });
    await screen.findByLabelText("Nombre d'exports", {}, { timeout: 5000 });
    incident.seuilsFixes = { ...incident.seuilsFixes, version: 3 };

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les règles" }));

    // Assert
    expect(await screen.findByText("Ce contenu a été modifié entre-temps par une autre personne.")).toBeInTheDocument();
  });

  it("annonce un registre vide", async () => {
    // Act
    rendreRoute("/administration/securite", { incident: new IncidentMemoire() });

    // Assert
    expect(await screen.findByText("Aucun événement de sécurité.", {}, { timeout: 5000 })).toBeInTheDocument();
  });

  it("annonce un refus de lecture des seuils", async () => {
    // Arrange
    const incident = new IncidentMemoire();
    incident.estRefuse = true;

    // Act
    rendreRoute("/administration/securite", { incident });

    // Assert
    expect(await screen.findByText("Vous n'avez pas la permission pour cette action.", {}, { timeout: 5000 })).toBeInTheDocument();
  });
});
