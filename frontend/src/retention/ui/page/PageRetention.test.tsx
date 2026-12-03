import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import type { Disposition, PurgeConsignee } from "../../domaine/modele/Retention";
import { violations } from "../../../test/accessibilite";
import { RetentionMemoire } from "../../../test/RetentionMemoire";
import { rendreRoute } from "../../../test/rendu";

const NOTIFICATIONS = "Notifications envoyées ou en échec — données administratives";
const CONSULTATIONS = "Journal des consultations sensibles — journaux d'audit";
const EVENEMENTS = "Événements de sécurité clos — preuves de sécurité";

const purge = (rang: number): PurgeConsignee => ({ id: `p-${String(rang)}`, categorie: rang === 21 ? "NOTIFICATIONS" : "JOURNAL_ACCES",
  famille: "ADMINISTRATIVE", operation: rang === 21 ? "ARCHIVAGE" : "DESTRUCTION", avant: "2026-10-13T03:00:00Z", detruites: rang * 10,
  executeeLe: "2026-11-12T03:00:00Z", acteur: rang === 21 ? "archiviste-2" : "tache-planifiee" });

const enAttente: Disposition = { id: "dis-9", categorie: "EVENEMENTS_SECURITE", famille: "SECURITE", demandeePar: "archiviste-9",
  demandeeLe: "2026-11-19T10:00:00Z", approuveePar: null, approuveeLe: null, volume: null };

function memoire(): RetentionMemoire {
  const retention = new RetentionMemoire();
  retention.durees = { NOTIFICATIONS: 30, EVENEMENTS_SECURITE: 3650 };
  retention.archivages = { EVENEMENTS_SECURITE: 7300 };
  retention.purges = Array.from({ length: 21 }, (_valeur, indice) => purge(21 - indice));
  return retention;
}

const groupe = (nom: string) => screen.findByRole("group", { name: nom }, { timeout: 5000 });

describe("PageRetention", () => {
  it("affiche les durées par famille et le registre des opérations paginé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/retention", { retention: memoire() });
    await screen.findByRole("table", { name: "Opérations, de la plus récente à la plus ancienne" }, { timeout: 5000 });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "10" })).toBeInTheDocument();
    expect(within(await groupe(NOTIFICATIONS)).getByLabelText("Durée active (jours)")).toHaveValue("30");
    expect(within(await groupe(EVENEMENTS)).getByLabelText("Durée d'archivage (jours)")).toHaveValue("7300");
    expect(within(await groupe(EVENEMENTS)).getByText(/Toujours archivée/)).toBeInTheDocument();
    expect(within(await groupe(CONSULTATIONS)).getByText("En jours, de 365 à 3650. Laissez vide pour conserver sans limite."))
      .toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("montre l'opération, la famille et l'auteur d'une opération consignée", async () => {
    // Act
    rendreRoute("/administration/retention", { retention: memoire() });

    // Assert
    const ligne = await screen.findByRole("row", { name: /Notifications envoyées ou en échec/ }, { timeout: 5000 });
    expect(within(ligne).getByRole("cell", { name: "Archivage" })).toBeInTheDocument();
    expect(within(ligne).getByRole("cell", { name: "archiviste-2" })).toBeInTheDocument();
    expect(screen.getAllByRole("cell", { name: "Tâche planifiée" }).length).toBeGreaterThan(0);
  });

  it("enregistre les durées actives et d'archivage saisies et retire celles laissées vides", async () => {
    // Arrange
    const retention = memoire();
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/retention", { retention });
    await utilisateur.clear(within(await groupe(NOTIFICATIONS)).getByLabelText("Durée active (jours)"));
    await utilisateur.type(within(await groupe(CONSULTATIONS)).getByLabelText("Durée active (jours)"), " 730 ");
    await utilisateur.type(within(await groupe(CONSULTATIONS)).getByLabelText("Durée d'archivage (jours)"), "365");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les durées" }));

    // Assert
    expect(await screen.findByText("Durées enregistrées.")).toBeInTheDocument();
    expect(retention.durees).toEqual({ CONSULTATIONS_SENSIBLES: 730, EVENEMENTS_SECURITE: 3650 });
    expect(retention.archivages).toEqual({ CONSULTATIONS_SENSIBLES: 365, EVENEMENTS_SECURITE: 7300 });
  });

  it("signale sous le champ une durée d'archivage hors bornes", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/retention", { retention: memoire() });
    await utilisateur.type(within(await groupe(NOTIFICATIONS)).getByLabelText("Durée d'archivage (jours)"), "10");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les durées" }));

    // Assert
    expect(await within(await groupe(NOTIFICATIONS)).findByText(/compris dans les bornes/)).toBeInTheDocument();
    expect(within(await groupe(NOTIFICATIONS)).getByLabelText("Durée d'archivage (jours)")).toHaveAttribute("aria-invalid", "true");
    expect(within(await groupe(NOTIFICATIONS)).getByLabelText("Durée active (jours)")).toHaveAttribute("aria-invalid", "false");
    expect(await violations(container)).toEqual([]);
  });

  it("demande la disposition d'une catégorie clinique après confirmation", async () => {
    // Arrange
    const retention = memoire();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/retention", { retention });
    await utilisateur.click(await screen.findByRole("button", { name: "Demander la disposition — Événements de sécurité clos" },
      { timeout: 5000 }));
    const modale = await screen.findByRole("dialog");
    expect(await violations(container)).toEqual([]);

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Demander" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "En attente d'approbation" })).toBeInTheDocument();
    expect(retention.dispositions).toHaveLength(1);
  });

  it("approuve la demande d'une autre personne", async () => {
    // Arrange
    const retention = memoire();
    retention.dispositions = [enAttente];
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/retention", { retention });
    await utilisateur.click(await screen.findByRole("button", { name: "Approuver la disposition — Événements de sécurité clos" },
      { timeout: 5000 }));

    // Act
    await utilisateur.click(within(await screen.findByRole("dialog")).getByRole("button", { name: "Approuver et détruire" }));

    // Assert
    expect(await screen.findByRole("cell", { name: /Approuvée par archiviste-1 .* 3 archives détruites/ })).toBeInTheDocument();
  });

  it("refuse dans la modale l'approbation par la personne qui a demandé", async () => {
    // Arrange
    const retention = memoire();
    retention.dispositions = [{ ...enAttente, demandeePar: "archiviste-1" }];
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/retention", { retention });
    await utilisateur.click(await screen.findByRole("button", { name: /Approuver la disposition/ }, { timeout: 5000 }));
    const modale = await screen.findByRole("dialog");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Approuver et détruire" }));

    // Assert
    expect(await within(modale).findByText(/autre personne que celle qui l'a demandée/)).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("ferme la confirmation sans rien demander", async () => {
    // Arrange
    const retention = memoire();
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/retention", { retention });
    await utilisateur.click(await screen.findByRole("button", { name: /Demander la disposition — Événements de sécurité clos/ }, { timeout: 5000 }));

    // Act
    await utilisateur.click(within(await screen.findByRole("dialog")).getByRole("button", { name: "Annuler" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(retention.dispositions).toEqual([]);
  });

  it("annonce un registre et des dispositions vides", async () => {
    // Act
    rendreRoute("/administration/retention", { retention: new RetentionMemoire() });

    // Assert
    expect(await screen.findByText("Aucune opération effectuée.", {}, { timeout: 5000 })).toBeInTheDocument();
    expect(await screen.findByText("Aucune demande de disposition.")).toBeInTheDocument();
  });

  it("annonce un refus de lecture", async () => {
    // Arrange
    const retention = new RetentionMemoire();
    retention.estRefuse = true;

    // Act
    rendreRoute("/administration/retention", { retention });

    // Assert
    await vi.waitFor(() => { expect(screen.getAllByText("Vous n'avez pas la permission pour cette action.")).toHaveLength(2); },
      { timeout: 5000 });
  });

  it("signale l'échec de lecture des dispositions", async () => {
    // Arrange
    const retention = memoire();
    retention.dispositionsRefusees = true;

    // Act
    rendreRoute("/administration/retention", { retention });

    // Assert
    const section = await screen.findByRole("region", { name: "Dispositions" }, { timeout: 5000 });
    expect(await within(section).findByRole("alert")).toBeInTheDocument();
  });
});
