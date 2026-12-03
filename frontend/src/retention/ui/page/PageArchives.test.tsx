import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import type { ContenuArchive } from "../../domaine/modele/Retention";
import { violations } from "../../../test/accessibilite";
import { RetentionMemoire } from "../../../test/RetentionMemoire";
import { rendreRoute } from "../../../test/rendu";

const evenement: ContenuArchive = { document: { id: "doc-1", famille: "SECURITE", categorie: "EVENEMENTS_SECURITE", sourceId: "s-1",
  referenceLe: "2024-01-20T10:00:00Z", archiveLe: "2026-11-12T03:00:00Z" }, contenu: "{\"evenement\":{\"nature\":\"ACCES_ANORMAL\"}}" };
const notification: ContenuArchive = { document: { ...evenement.document, id: "doc-2", famille: "ADMINISTRATIVE", categorie: "NOTIFICATIONS" },
  contenu: "texte brut" };

function memoire(): RetentionMemoire {
  const retention = new RetentionMemoire();
  retention.archives = [evenement, notification];
  return retention;
}

describe("PageArchives", () => {
  it("liste l'archive et montre le contenu d'un document en lecture seule", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/archives", { retention: memoire() });
    const ligne = await screen.findByRole("row", { name: /Événements de sécurité clos/ }, { timeout: 5000 });

    // Act
    await utilisateur.click(within(ligne).getByRole("button", { name: /Consulter le document du/ }));

    // Assert
    const modale = await screen.findByRole("dialog", { name: "Document archivé — Événements de sécurité clos" });
    expect(await within(modale).findByRole("textbox", { name: "Contenu tel qu'archivé" })).toHaveDisplayValue(/"nature": "ACCES_ANORMAL"/);
    expect(await violations(container)).toEqual([]);
  });

  it("filtre l'archive par catégorie et rend tel quel un contenu non JSON", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/archives", { retention: memoire() });
    await utilisateur.selectOptions(await screen.findByLabelText("Catégorie", {}, { timeout: 5000 }), "NOTIFICATIONS");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Afficher" }));

    // Assert
    await screen.findByRole("row", { name: /Notifications envoyées/ });
    expect(screen.queryByRole("row", { name: /Événements de sécurité clos/ })).not.toBeInTheDocument();
    await utilisateur.click(screen.getByRole("button", { name: /Consulter le document du/ }));
    expect(await screen.findByRole("textbox", { name: "Contenu tel qu'archivé" })).toHaveValue("texte brut");
  });

  it("annonce une archive vide", async () => {
    // Act
    rendreRoute("/administration/archives", { retention: new RetentionMemoire() });

    // Assert
    expect(await screen.findByText("Aucun document archivé.", {}, { timeout: 5000 })).toBeInTheDocument();
  });

  it("annonce un refus de lecture de l'archive", async () => {
    // Arrange
    const retention = new RetentionMemoire();
    retention.estRefuse = true;

    // Act
    rendreRoute("/administration/archives", { retention });

    // Assert
    expect(await screen.findByText("Vous n'avez pas la permission pour cette action.", {}, { timeout: 5000 })).toBeInTheDocument();
  });

  it("signale un document disparu de l'archive", async () => {
    // Arrange
    const retention = memoire();
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/archives", { retention });
    const ligne = await screen.findByRole("row", { name: /Événements de sécurité clos/ }, { timeout: 5000 });
    retention.archives = [];

    // Act
    await utilisateur.click(within(ligne).getByRole("button", { name: /Consulter le document du/ }));

    // Assert
    expect(await within(await screen.findByRole("dialog")).findByRole("alert")).toBeInTheDocument();
  });

  it("ferme le document consulté", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/archives", { retention: memoire() });
    const ligne = await screen.findByRole("row", { name: /Événements de sécurité clos/ }, { timeout: 5000 });
    await utilisateur.click(within(ligne).getByRole("button", { name: /Consulter le document du/ }));

    // Act
    await utilisateur.click(within(await screen.findByRole("dialog")).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
