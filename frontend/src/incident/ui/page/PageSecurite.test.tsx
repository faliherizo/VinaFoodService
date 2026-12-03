import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import type { EvenementSecurite } from "../../domaine/modele/Incident";
import { violations } from "../../../test/accessibilite";
import { IncidentMemoire } from "../../../test/IncidentMemoire";
import { rendreRoute } from "../../../test/rendu";

export const evenement = (rang: number, statut: "OUVERT" | "CLOS" = "OUVERT"): EvenementSecurite => ({ id: `e-${String(rang)}`,
  nature: "ACCES_ANORMAL", acteurEnCause: `acteur-${String(rang)}`, signaleLe: "2026-11-12T21:00:00Z", statut, rapport: null, closLe: null,
  rubriques: { renseignementsVises: "Identifiants de 4 dossiers", circonstances: "Démasquages répétés", periodeDebut: "2026-11-12T20:00:00Z",
    periodeFin: "2026-11-12T21:00:00Z", priseConnaissance: "2026-11-12T21:00:00Z", personnesConcernees: rang, personnesAuQuebec: rang,
    mesures: "Signalement immédiat" } });

describe("PageSecurite", () => {
  it("affiche les seuils de la plateforme et le registre paginé (ST-12 a)", async () => {
    // Arrange
    const incident = new IncidentMemoire();
    incident.evenements = Array.from({ length: 21 }, (_valeur, indice) => evenement(21 - indice));
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/securite", { incident });
    await screen.findByRole("table", { name: "Événements de sécurité, du plus récent au plus ancien" }, { timeout: 5000 });
    expect(screen.getByText("Seuils de la plateforme : fixez les vôtres selon la politique de votre organisation.")).toBeInTheDocument();

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "acteur-1" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("fixe les seuils du tenant après avoir signalé un seuil hors bornes", async () => {
    // Arrange
    const incident = new IncidentMemoire();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/securite", { incident });
    const seuil = await screen.findByLabelText("Nombre de démasquages", {}, { timeout: 5000 });
    await utilisateur.clear(seuil);
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les seuils" }));
    expect(await screen.findByText("Indiquez un seuil de 1 à 1 000 démasquages.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(seuil, "5");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les seuils" }));

    // Assert
    expect(await screen.findByText("Seuils enregistrés.")).toBeInTheDocument();
    expect(incident.seuilsFixes).toEqual({ seuil: 5, fenetreMinutes: 60, estParDefaut: false });
    expect(await screen.findByText("Seuils propres à votre organisation.")).toBeInTheDocument();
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
