import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF08 } from "../src/donnees";

/**
 * VF-08 — menus d'un cycle, règles de composition et validation : la grille, les contrôles, le coût prévisionnel et chaque modale
 * sont contrôlés (axe-core, débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est enregistré : le
 * jeu de démonstration suffit et le cycle d'hiver reste en brouillon d'un tir à l'autre.
 */
test.describe("VF-08 — menus, règles de composition et validation", () => {
  test("la grille du cycle publie les contrôles et le coût prévisionnel (EF-18, EF-20, EF-27)", async ({ page }) => {
    // Act
    await page.goto(`/planification/cycles/${VF08.cycleId}`);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF08.cycle })).toBeVisible();
    await expect(page.getByRole("button", { name: VF08.aller })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("« Aller » d'un contrôle place le focus sur le repas en cause (EF-20)", async ({ page }) => {
    // Arrange
    await page.goto(`/planification/cycles/${VF08.cycleId}`);

    // Act
    await page.getByRole("button", { name: VF08.aller }).click();

    // Assert
    await expect(page.locator(`[id^="${VF08.cellule}"]:focus`)).toHaveCount(1);
  });

  test("la modale de choix du repas est conforme (EF-11, EF-18)", async ({ page }) => {
    // Arrange
    await page.goto(`/planification/cycles/${VF08.cycleId}`);

    // Act
    await page.getByRole("button", { name: VF08.composer }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: VF08.titreChoix });
    await expect(modale.getByText(VF08.metsDuChoix).first()).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la modale de l'historique des modifications est conforme (EF-22)", async ({ page }) => {
    // Arrange
    await page.goto(`/planification/cycles/${VF08.cycleId}`);

    // Act
    await page.getByRole("button", { name: VF08.historique }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF08.titreHistorique })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la modale d'ajout d'une règle de composition est conforme (EF-18)", async ({ page }) => {
    // Arrange
    await page.goto(VF08.reglesChemin);

    // Act
    await page.getByRole("button", { name: VF08.ajouterRegle }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF08.titreAjoutRegle })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la modale des familles d'un mets est conforme (EF-18)", async ({ page }) => {
    // Arrange
    await page.goto(VF08.reglesChemin);

    // Act
    await page.getByRole("button", { name: VF08.classerMets }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF08.titreFamilles })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });
});
