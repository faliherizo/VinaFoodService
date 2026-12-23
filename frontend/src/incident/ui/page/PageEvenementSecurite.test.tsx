import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { IncidentMemoire } from "../../../test/IncidentMemoire";
import { rendreRoute } from "../../../test/rendu";
import { evenement } from "./PageSecurite.test";

describe("PageEvenementSecurite", () => {
  it("publie les facteurs de la détection sur la fiche (VF-76, ADR 0104)", async () => {
    // Arrange
    const incident = new IncidentMemoire();
    incident.evenements = [{ ...evenement(5), nature: "ECHECS_AUTHENTIFICATION_REPETES", facteurs: { nombre: 11, seuil: 10, fenetreMinutes: 15 } }];

    // Act
    const { container } = rendreRoute("/administration/securite/e-5", { incident });

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Événement de sécurité : Échecs d'authentification répétés" },
      { timeout: 5000 })).toBeInTheDocument();
    expect(screen.getByText("Détection : 11 en 15 minutes, au-delà du seuil de 10.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("présente les six rubriques puis les complète en modale (ST-12 a, règle 4)", async () => {
    // Arrange
    const incident = new IncidentMemoire();
    incident.evenements = [evenement(4)];
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/securite/e-4", { incident });
    expect(await screen.findByRole("heading", { level: 1, name: "Événement de sécurité : Accès anormal" }, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.getByText("4, dont 4 au Québec")).toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: "Compléter les rubriques" }));
    const modale = screen.getByRole("dialog");
    await utilisateur.clear(within(modale).getByLabelText("Mesures prises ou envisagées"));
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les rubriques" }));
    expect(await within(modale).findByText("Complétez les six rubriques : textes non vides, période dans l'ordre, nombres de personnes cohérents."))
      .toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale).getByLabelText("Mesures prises ou envisagées"), "Compte suspendu");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Enregistrer les rubriques" }));

    // Assert
    expect(await screen.findByText("Compte suspendu")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("clôt par le rapport post-événement et n'offre plus aucune action (CA-4)", async () => {
    // Arrange
    const incident = new IncidentMemoire();
    incident.evenements = [evenement(2)];
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/securite/e-2", { incident });
    await utilisateur.click(await screen.findByRole("button", { name: "Clore par le rapport post-événement" }, { timeout: 5000 }));
    const modale = screen.getByRole("dialog");
    await utilisateur.click(within(modale).getByRole("button", { name: "Clore par le rapport post-événement" }));
    expect(await within(modale).findByText("Complétez cette partie du rapport post-événement.")).toBeInTheDocument();
    await utilisateur.type(within(modale).getByLabelText("Causes"), "Session partagée");
    await utilisateur.type(within(modale).getByLabelText("Actions entreprises"), "Compte suspendu");
    await utilisateur.type(within(modale).getByLabelText("Mesures pour éviter un nouvel événement"), "Verrouillage automatique");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Clore par le rapport post-événement" }));

    // Assert
    expect(await screen.findByRole("heading", { level: 2, name: "Rapport post-événement" })).toBeInTheDocument();
    expect(screen.getByText("Verrouillage automatique")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Compléter les rubriques" })).not.toBeInTheDocument();
  });

  it("annonce un événement introuvable", async () => {
    // Act
    rendreRoute("/administration/securite/e-inconnu", { incident: new IncidentMemoire() });

    // Assert
    expect(await screen.findByText("Cet événement de sécurité est introuvable.", {}, { timeout: 5000 })).toBeInTheDocument();
  });
});
