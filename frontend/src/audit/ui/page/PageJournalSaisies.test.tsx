import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import type { TraceSaisie } from "../../domaine/modele/Saisies";
import { violations } from "../../../test/accessibilite";
import { AuditMemoire } from "../../../test/AuditMemoire";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { rendreRoute } from "../../../test/rendu";

function trace(valeurs: Partial<TraceSaisie> = {}): TraceSaisie {
  return { id: "t-1", nature: "prevision.presence-reelle", objet: "s-camp|2026-12-03|diner", siteId: "s-camp", jour: "2026-12-03", valeur: 310,
    contenu: {}, saisieLe: "2026-12-04T13:05:00Z", auteur: { nom: null, roles: ["Chef cuisinier", "Gérant"] }, ...valeurs };
}

const TRACES = [trace(), trace({ id: "t-2", nature: "production.repas", objet: "o-2", jour: null, valeur: null, auteur: { nom: "Line Tremblay", roles: [] } }),
  trace({ id: "t-3", nature: "inventaire.compte", objet: "o-3", auteur: { nom: null, roles: [] } }),
  trace({ id: "t-4", nature: "integration.nouvelle", objet: "o-4" })];

function rendre(chemin: string, traces: readonly TraceSaisie[] = TRACES) {
  const audit = new AuditMemoire();
  audit.tracesSaisies = [...traces];
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "audit.saisies.lire", "pilotage.anomalies.lire"];
  return { ...rendreRoute(chemin, { audit, configuration }), audit };
}

describe("PageJournalSaisies", () => {
  it("liste les saisies avec leur nature, jour, valeur et auteur réduit à ses rôles, sans violation", async () => {
    // Act
    const { container, audit } = rendre("/administration/saisies");

    // Assert
    const tableau = await screen.findByRole("table", { name: "Saisies, de la plus récente à la plus ancienne" });
    expect(within(tableau).getAllByRole("row")).toHaveLength(5);
    expect(within(tableau).getAllByText("Présences réelles")).not.toHaveLength(0);
    expect(within(tableau).getAllByText("Rôles : Chef cuisinier et Gérant")).toHaveLength(2);
    expect(within(tableau).getByText("Line Tremblay")).toBeInTheDocument();
    expect(within(tableau).getByText("Rôle non communiqué")).toBeInTheDocument();
    expect(within(tableau).getByText("integration.nouvelle")).toBeInTheDocument();
    expect(within(tableau).getAllByText("—")).toHaveLength(2);
    expect(screen.getByText("4 saisies.")).toBeInTheDocument();
    expect(within(screen.getByRole("navigation", { name: "Journaux et anomalies" })).getByRole("link", { name: "Journal d'audit des saisies" })).toHaveAttribute("aria-current", "page");
    expect(audit.demandesSaisies[0]).toEqual({ criteres: { nature: "", objet: "", debut: "", fin: "" }, page: 1, taille: 20 });
    expect(await violations(container)).toEqual([]);
  });

  it("ouvre l'historique d'une donnée reçue d'une anomalie", async () => {
    // Act
    rendre("/administration/saisies?objet=o-2");

    // Assert
    expect(await screen.findByText("1 saisie.")).toBeInTheDocument();
    expect(screen.getByLabelText("Donnée")).toHaveValue("o-2");
  });

  it("filtre par nature et période, et garde les critères dans l'adresse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre("/administration/saisies");
    await screen.findByRole("table");
    await utilisateur.selectOptions(screen.getByLabelText("Nature"), "Production d'un repas");
    await utilisateur.type(screen.getByLabelText("Du"), "2026-12-01");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Filtrer" }));

    // Assert
    expect(await screen.findByText("1 saisie.")).toBeInTheDocument();
    expect(routeur.state.location.search).toBe("?nature=production.repas&debut=2026-12-01");
  });

  it("relie à la fin de période le refus du serveur, sans violation", async () => {
    // Act
    const { container } = rendre("/administration/saisies?debut=2026-12-05&fin=2026-12-01");

    // Assert
    expect(await screen.findByText("La période va du début à la fin et compte au plus 366 jours.")).toBeInTheDocument();
    expect(screen.getByLabelText("Au")).toHaveAttribute("aria-invalid", "true");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce l'absence de saisie", async () => {
    // Act
    rendre("/administration/saisies", []);

    // Assert
    expect(await screen.findByText("Aucune saisie pour ces critères.")).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("pagine le journal et garde la page dans l'adresse", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { routeur } = rendre("/administration/saisies", Array.from({ length: 23 }, (_, rang) => trace({ id: `t-${String(rang)}` })));
    await screen.findByRole("table");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    await waitFor(() => { expect(screen.getAllByRole("row")).toHaveLength(4); });
    expect(routeur.state.location.search).toBe("?page=2");
  });
});
