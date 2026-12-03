import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import type { ExportConsigne } from "../../domaine/modele/Export";
import { violations } from "../../../test/accessibilite";
import { PortabiliteMemoire } from "../../../test/PortabiliteMemoire";
import { rendreRoute } from "../../../test/rendu";

const consigne = (rang: number): ExportConsigne => ({ id: `e-${String(rang)}`, acteur: `admin-${String(rang)}`, motif: `Motif ${String(rang)}`,
  demandeeLe: "2026-11-12T15:00:00Z" });

describe("PagePortabilite", () => {
  it("liste les exports consignés et pagine", async () => {
    // Arrange
    const portabilite = new PortabiliteMemoire();
    portabilite.exports = Array.from({ length: 21 }, (_valeur, indice) => consigne(21 - indice));
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/portabilite", { portabilite });
    await screen.findByRole("table", { name: "Exports, du plus récent au plus ancien" }, { timeout: 5000 });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Motif 1" })).toBeInTheDocument();
    expect(screen.queryByRole("cell", { name: "Motif 21" })).not.toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("refuse dans la modale une demande sans motif suffisant", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/portabilite", { portabilite: new PortabiliteMemoire() });
    await utilisateur.click(await screen.findByRole("button", { name: "Exporter toutes les données" }, { timeout: 5000 }));
    const modale = screen.getByRole("dialog");
    await utilisateur.type(within(modale).getByLabelText("Motif de l'export"), "abc");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Exporter l'archive" }));

    // Assert
    expect(await within(modale).findByText("Indiquez le motif de l'export, de 5 à 500 caractères.")).toBeInTheDocument();
    expect(within(modale).getByLabelText("Motif de l'export")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("enregistre l'archive, ferme la modale et montre la demande au registre", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/portabilite", { portabilite: new PortabiliteMemoire() });
    await utilisateur.click(await screen.findByRole("button", { name: "Exporter toutes les données" }, { timeout: 5000 }));
    await utilisateur.type(screen.getByLabelText("Motif de l'export"), "Réversibilité de fin de contrat");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter l'archive" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Réversibilité de fin de contrat" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("annonce un registre vide", async () => {
    // Act
    rendreRoute("/administration/portabilite", { portabilite: new PortabiliteMemoire() });

    // Assert
    expect(await screen.findByText("Aucun export demandé.", {}, { timeout: 5000 })).toBeInTheDocument();
  });

  it("annonce un refus de lecture du registre", async () => {
    // Arrange
    const portabilite = new PortabiliteMemoire();
    portabilite.estRefuse = true;

    // Act
    rendreRoute("/administration/portabilite", { portabilite });

    // Assert
    expect(await screen.findByText("Vous n'avez pas la permission pour cette action.", {}, { timeout: 5000 })).toBeInTheDocument();
  });

  it("ferme la modale sans exporter", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/portabilite", { portabilite: new PortabiliteMemoire() });
    await utilisateur.click(await screen.findByRole("button", { name: "Exporter toutes les données" }, { timeout: 5000 }));

    // Act
    await utilisateur.click(within(screen.getByRole("dialog")).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("annonce la préparation d'une archive longue et désactive le bouton", async () => {
    // Arrange
    const portabilite = new PortabiliteMemoire();
    portabilite.estLong = true;
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/portabilite", { portabilite });
    await utilisateur.click(await screen.findByRole("button", { name: "Exporter toutes les données" }, { timeout: 5000 }));
    await utilisateur.type(screen.getByLabelText("Motif de l'export"), "Audit de sécurité annuel");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Exporter l'archive" }));

    // Assert
    expect(await screen.findByRole("button", { name: "Préparation de l'archive…" })).toBeDisabled();
  });
});
