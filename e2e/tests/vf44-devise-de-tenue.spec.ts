import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF44 } from "../src/donnees";

/**
 * VF-44 — devise de tenue et taux de change (EF-51, EF-52 ; ADR 0172) : onglet « Devises » des budgets, ses deux modales et le refus
 * nommé d'un taux sans date ; chaque état est contrôlé (axe-core, débordement, cibles ≥ 44 px, superposition) à chaque largeur de
 * référence. Rien n'est écrit : la liste vient d'une route simulée, l'ajout est refusé par le serveur, la devise n'est pas soumise.
 */
test.describe("VF-44 — devise de tenue et taux de change", () => {
  test.beforeEach(async ({ page }) => {
    await page.route(VF44.routeTaux, (route) => route.fulfill({ json: VF44.taux }));
    await page.goto(VF44.cheminBudgets);
  });

  test("l'onglet Devises présente la devise de tenue et les taux datés (EF-51)", async ({ page }) => {
    // Act
    await page.getByRole("tab", { name: VF44.libelles.ongletDevises, exact: true }).click();

    // Assert
    const panneau = page.getByRole("tabpanel", { name: VF44.libelles.ongletDevises });
    await expect(panneau.getByText(VF44.textes.tenue)).toBeVisible();
    await expect(panneau.getByRole("row", { name: /USD/u })).toContainText(VF44.textes.saisie);
    await expect(panneau.getByRole("button", { name: VF44.libelles.changer, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la modale de la devise de tenue s'ouvre sans rien soumettre (EF-52)", async ({ page }) => {
    // Arrange
    await page.getByRole("tab", { name: VF44.libelles.ongletDevises, exact: true }).click();

    // Act
    await page.getByRole("button", { name: VF44.libelles.changer, exact: true }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF44.libelles.titreTenue })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("un taux sans date est refusé sous son champ (EF-51)", async ({ page }) => {
    // Arrange
    await page.getByRole("tab", { name: VF44.libelles.ongletDevises, exact: true }).click();
    await page.getByRole("button", { name: VF44.libelles.ajouter, exact: true }).click();
    const modale = page.getByRole("dialog", { name: VF44.libelles.titreTaux });
    await modale.getByLabel(VF44.libelles.devise, { exact: true }).fill("USD");
    await modale.getByLabel(VF44.libelles.date, { exact: true }).fill("");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");

    // Act
    await modale.getByRole("button", { name: VF44.libelles.enregistrerTaux, exact: true }).click();

    // Assert
    await expect(modale.getByText(VF44.textes.dateRequise)).toBeVisible();
    await expect(modale.getByLabel(VF44.libelles.date, { exact: true })).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });
});
