import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import type { Consultation } from "../../domaine/modele/Preuves";
import { violations } from "../../../test/accessibilite";
import { AuditMemoire } from "../../../test/AuditMemoire";
import { rendreRoute } from "../../../test/rendu";

const consultation = (rang: number, acteur: string): Consultation => ({ id: `c-${String(rang)}`, acteur, nature: rang === 1
  ? "EXPORT_NOMINATIF" : "DEMASQUAGE_IDENTIFIANT", patient: `p-${String(rang)}`, element: `e-${String(rang)}`,
motif: rang === 2 ? null : `Motif ${String(rang)}`, horodatage: "2026-11-12T15:00:00Z" });

function memoire(): AuditMemoire {
  const audit = new AuditMemoire();
  audit.consultationsFixees = Array.from({ length: 21 }, (_valeur, indice) => consultation(21 - indice, indice === 0 ? "admin-2" : "admin-1"));
  return audit;
}

describe("PagePreuves", () => {
  it("liste les consultations sensibles et pagine côté serveur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/preuves", { audit: memoire() });
    await screen.findByRole("table", { name: "Consultations sensibles, de la plus récente à la plus ancienne" }, { timeout: 5000 });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    const ligne = await screen.findByRole("row", { name: /Export nominatif/ });
    expect(within(ligne).getByRole("cell", { name: "Motif 1" })).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("filtre par acteur et signale une période invalide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/preuves", { audit: memoire() });
    const filtres = await screen.findByRole("form", { name: "Filtrer les consultations" }, { timeout: 5000 });
    await utilisateur.type(within(filtres).getByLabelText("Acteur"), "admin-2");

    // Act
    await utilisateur.click(within(filtres).getByRole("button", { name: "Filtrer" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Motif 21" })).toBeInTheDocument();
    expect(screen.getAllByRole("row")).toHaveLength(2);
    await utilisateur.type(within(filtres).getByLabelText("Premier jour"), "2026-11-12");
    await utilisateur.type(within(filtres).getByLabelText("Dernier jour"), "2026-11-01");
    await utilisateur.click(within(filtres).getByRole("button", { name: "Filtrer" }));
    expect(await screen.findByText("La période va du début à la fin et compte au plus 366 jours.")).toBeInTheDocument();
  });

  it("affiche un motif absent par un tiret et annonce un journal vide", async () => {
    // Arrange
    const audit = new AuditMemoire();
    audit.consultationsFixees = [consultation(2, "admin-1")];

    // Act
    rendreRoute("/administration/preuves", { audit });

    // Assert
    expect(await screen.findByRole("cell", { name: "—" }, { timeout: 5000 })).toBeInTheDocument();
  });

  it("annonce un journal sans consultation", async () => {
    // Act
    rendreRoute("/administration/preuves", { audit: new AuditMemoire() });

    // Assert
    expect(await screen.findByText("Aucune consultation sensible pour ces critères.", {}, { timeout: 5000 })).toBeInTheDocument();
  });

  it("vérifie l'isolement à la demande et l'annonce conforme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/preuves", { audit: new AuditMemoire() });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Vérifier l'isolement" }, { timeout: 5000 }));

    // Assert
    expect(await screen.findByText("Conforme : 1 tables isolées, aucun contournement possible.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un isolement non conforme et les tables en cause", async () => {
    // Arrange
    const audit = new AuditMemoire();
    audit.attestation = { estConforme: false, roleSansContournement: false, inspecteLe: "2026-11-12T21:00:00Z",
      tables: [{ table: "parcours.sejour", rlsActive: true, rlsForcee: false, politique: true, suppression: false },
        { table: "patient.patient", rlsActive: true, rlsForcee: true, politique: true, suppression: false }] };
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/preuves", { audit });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Vérifier l'isolement" }, { timeout: 5000 }));

    // Assert
    expect(await screen.findByText("Non conforme : des tables ne sont pas isolées.")).toBeInTheDocument();
    expect(screen.getByText("Le rôle de l'application peut contourner la sécurité par ligne.")).toBeInTheDocument();
    expect(within(screen.getByRole("list", { name: "Tables non isolées" })).getAllByRole("listitem")).toHaveLength(1);
  });

  it("produit le dossier de preuves et ferme la modale", async () => {
    // Arrange
    const audit = new AuditMemoire();
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/preuves", { audit });
    await utilisateur.click(await screen.findByRole("button", { name: "Produire un dossier de preuves" }, { timeout: 5000 }));
    const modale = screen.getByRole("dialog");
    await utilisateur.click(within(modale).getByRole("button", { name: "Produire le dossier" }));
    expect(await within(modale).findByText("Indiquez le début de la période.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
    await utilisateur.type(within(modale).getByLabelText("Premier jour"), "2026-11-01");
    await utilisateur.type(within(modale).getByLabelText("Dernier jour"), "2026-11-12");

    // Act
    await utilisateur.click(within(modale).getByRole("button", { name: "Produire le dossier" }));

    // Assert
    expect(await screen.findByRole("button", { name: "Produire un dossier de preuves" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(audit.dossiers).toEqual([{ debut: "2026-11-01", fin: "2026-11-12" }]);
  });

  it("annonce un refus de l'attestation d'isolement", async () => {
    // Arrange
    const audit = new AuditMemoire();
    audit.isolementRefuse = true;
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/preuves", { audit });

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Vérifier l'isolement" }, { timeout: 5000 }));

    // Assert
    expect(await screen.findByText("Vous n'avez pas la permission pour cette action.")).toBeInTheDocument();
  });
});
