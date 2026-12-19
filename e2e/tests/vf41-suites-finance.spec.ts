import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF41 } from "../src/donnees";

/**
 * VF-41 — suites de la finance (EF-43, EF-51) : export CSV du contrôle, pièces jointes d'une demande et file de reprise des
 * imputations ; chaque état est contrôlé (axe-core, débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence.
 * Rien n'est écrit : l'export est une lecture, la pièce sans fichier est refusée avant tout envoi, la file vient d'une route simulée.
 */
test.describe("VF-41 — suites de la finance", () => {
  test("le contrôle de la semaine s'exporte en CSV (EF-43)", async ({ page }) => {
    // Arrange
    await page.goto(VF41.cheminControle);
    await expect(page.getByRole("button", { name: VF41.libelles.exporter, exact: true })).toBeEnabled();
    const telechargement = page.waitForEvent("download");

    // Act
    await page.getByRole("button", { name: VF41.libelles.exporter, exact: true }).click();

    // Assert
    expect((await telechargement).suggestedFilename()).toMatch(/^controle-prix-\d{4}-W\d{2}\.csv$/u);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une pièce jointe exige un fichier, rien n'est déposé (EF-43)", async ({ page }) => {
    // Arrange
    await page.goto(VF41.cheminControle);
    await page.getByRole("tab", { name: VF41.libelles.ongletDemandes, exact: true }).click();
    await page.getByRole("button", { name: VF41.libelles.ouvrirDemande, exact: true }).click();
    const modale = page.getByRole("dialog", { name: VF41.libelles.titreDemande });
    await expect(modale.getByRole("heading", { name: VF41.libelles.piecesJointes, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");

    // Act
    await modale.getByRole("button", { name: VF41.libelles.joindre, exact: true }).click();

    // Assert
    await expect(modale.getByText(VF41.textes.pieceRequise)).toBeVisible();
    await expect(modale.getByLabel(VF41.libelles.fichier, { exact: true })).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("la file de reprise présente une imputation abandonnée et sa relance (EF-51)", async ({ page }) => {
    // Arrange
    await page.route(VF41.routeImputations, (route) => route.fulfill({ json: VF41.imputations }));
    await page.goto(VF41.cheminBudgets);

    // Act
    await page.getByRole("tab", { name: VF41.libelles.ongletImputations, exact: true }).click();

    // Assert
    const panneau = page.getByRole("tabpanel", { name: VF41.libelles.ongletImputations });
    await expect(panneau.getByRole("row", { name: /CR-E2E-VF41/u })).toContainText(VF41.textes.abandonnee);
    await expect(panneau.getByRole("button", { name: VF41.libelles.relancer, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
