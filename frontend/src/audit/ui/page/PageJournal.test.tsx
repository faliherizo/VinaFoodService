import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import type { EntreeJournal } from "../../domaine/modele/Journal";
import { violations } from "../../../test/accessibilite";
import { AuditMemoire } from "../../../test/AuditMemoire";
import { rendreRoute } from "../../../test/rendu";

const entree = (rang: number, domaine: string): EntreeJournal => ({ rang, horodatage: "2026-11-12T13:00:00Z", acteur: "admin-1", domaine,
  objet: `objet-${String(rang)}`, version: 1, contenu: {}, empreinte: "ab" });

function memoire(): AuditMemoire {
  const audit = new AuditMemoire();
  audit.entrees = Array.from({ length: 21 }, (_valeur, indice) => entree(21 - indice, indice === 0 ? "laboratoire.parametres.reviser"
    : "referentiel.catalogue.creer"));
  return audit;
}

describe("PageJournal", () => {
  it("liste les modifications, la plus récente d'abord, et pagine côté serveur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/journal", { audit: memoire() });
    await screen.findByRole("table", { name: /Modifications de la configuration/ }, { timeout: 5000 });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByRole("row", { name: /^1 / })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("filtre par famille et signale une période invalide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/journal", { audit: memoire() });
    const filtres = await screen.findByRole("form", { name: "Filtrer le journal" }, { timeout: 5000 });
    await utilisateur.type(within(filtres).getByLabelText("Famille"), "laboratoire");

    // Act
    await utilisateur.click(within(filtres).getByRole("button", { name: "Filtrer" }));

    // Assert
    expect(await screen.findByRole("row", { name: /laboratoire\.parametres\.reviser/ })).toBeInTheDocument();
    expect(screen.getAllByRole("row")).toHaveLength(2);
    await utilisateur.type(within(filtres).getByLabelText("Premier jour"), "2026-11-12");
    await utilisateur.type(within(filtres).getByLabelText("Dernier jour"), "2026-11-01");
    await utilisateur.click(within(filtres).getByRole("button", { name: "Filtrer" }));
    expect(await screen.findByText("La période va du début à la fin et compte au plus 366 jours.")).toBeInTheDocument();
  });

  it("montre les versions d'un objet et leurs écarts dans une modale", async () => {
    // Arrange
    const audit = memoire();
    audit.versionsFixees = [{ entree: { ...entree(21, "laboratoire.parametres.reviser"), version: 2 }, ecarts: [{ chemin: "formule.multiplicateur",
      nature: "MODIFICATION", avant: "1000", apres: "100" }, { chemin: "formule.etats[0]", nature: "RETRAIT", avant: "e", apres: null }] },
    { entree: entree(1, "laboratoire.parametres.creer"), ecarts: [] }];
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/journal", { audit });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Versions (entrée 21)" }, { timeout: 5000 }));

    // Assert
    const modale = screen.getByRole("dialog");
    expect(within(modale).getByRole("row", { name: "formule.multiplicateur Modifié 1000 100" })).toBeInTheDocument();
    expect(within(modale).getByRole("row", { name: "formule.etats[0] Retiré e —" })).toBeInTheDocument();
    expect(within(modale).getByText("Première version : aucun écart.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("vérifie l'intégrité et annonce une altération", async () => {
    // Arrange
    const audit = memoire();
    audit.verification = { estIntegre: false, entrees: 21, premierRangAltere: 7 };
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/journal", { audit });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Vérifier l'intégrité" }, { timeout: 5000 }));

    // Assert
    expect(await screen.findByText("Chaîne altérée à partir de l'entrée 7.")).toBeInTheDocument();
  });

  it("annonce une chaîne intègre et un journal vide", async () => {
    // Arrange
    const audit = new AuditMemoire();
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/journal", { audit });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Vérifier l'intégrité" }, { timeout: 5000 }));

    // Assert
    expect(await screen.findByText("Chaîne intègre : 0 entrées vérifiées.")).toBeInTheDocument();
    expect(screen.getByText("Aucune modification ne correspond.")).toBeInTheDocument();
  });

  it("exporte la preuve d'une période et signale une période incomplète", async () => {
    // Arrange
    const audit = memoire();
    const clic = vi.spyOn(HTMLAnchorElement.prototype, "click").mockImplementation(() => undefined);
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/journal", { audit });
    await utilisateur.click(await screen.findByRole("button", { name: "Exporter le journal" }, { timeout: 5000 }));
    const modale = screen.getByRole("dialog");
    await utilisateur.click(within(modale).getByRole("button", { name: "Exporter" }));
    await within(modale).findByText("Indiquez le début de la période.");
    await utilisateur.type(within(modale).getByLabelText("Premier jour"), "2026-11-01");
    await utilisateur.selectOptions(within(modale).getByLabelText("Format"), "JSON");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Exporter" }));

    // Assert
    await vi.waitFor(() => { expect(clic).toHaveBeenCalledOnce(); });
    expect(audit.exports).toEqual([{ debut: "2026-11-01", fin: "", format: "JSON" }]);
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    clic.mockRestore();
  });

  it("pagine les versions et referme leur modale", async () => {
    // Arrange
    const audit = memoire();
    audit.versionsFixees = [{ entree: entree(21, "laboratoire.parametres.reviser"), ecarts: [] }];
    audit.pagesDeVersions = 2;
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/journal", { audit });
    await utilisateur.click(await screen.findByRole("button", { name: "Versions (entrée 21)" }, { timeout: 5000 }));
    const modale = screen.getByRole("dialog");
    await utilisateur.click(within(modale).getByRole("button", { name: "Page suivante" }));
    expect(await within(modale).findByText("Page 2 sur 2")).toBeInTheDocument();

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("signale l'échec de lecture des versions et de la vérification", async () => {
    // Arrange
    const audit = memoire();
    audit.versions = () => Promise.reject(new Error("panne"));
    audit.verifier = () => Promise.reject(new Error("panne"));
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/journal", { audit });
    await utilisateur.click(await screen.findByRole("button", { name: "Vérifier l'intégrité" }, { timeout: 5000 }));

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Versions (entrée 21)" }));

    // Assert
    expect(await within(screen.getByRole("dialog")).findByRole("alert")).toBeInTheDocument();
    expect(await within(screen.getByRole("region", { name: "Intégrité du journal" })).findByRole("alert", {}, { timeout: 5000 }))
      .toBeInTheDocument();
  });
});
