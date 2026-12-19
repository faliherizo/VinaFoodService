import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF42 } from "../src/donnees";

/**
 * VF-42 — menu du jour de l'espace résident (EF-58, EF-03) : le cycle approuvé de démonstration de la cafétéria publie le menu
 * d'aujourd'hui ; onglets des repas, cartes des plats et changement de jour sont contrôlés (axe-core, débordement, cibles,
 * superposition) à chaque largeur de référence. Lecture seule : rien n'est écrit.
 */
test.describe("VF-42 — menu du jour", () => {
  test("le menu d'aujourd'hui présente ses repas en onglets et une carte par plat", async ({ page }) => {
    // Act
    await page.goto(VF42.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF42.titre })).toBeVisible();
    await expect(page.getByRole("heading", { level: 2, name: new RegExp(VF42.marqueAujourdhui.replace(/[()]/gu, "\\$&")) })).toBeVisible();
    await expect(page.getByRole("tablist", { name: VF42.repas })).toBeVisible();
    await page.getByRole("tab", { name: VF42.ongletDiner, exact: true }).click();
    const panneau = page.getByRole("tabpanel");
    await expect(panneau.getByRole("article", { name: VF42.platDiner, exact: true })).toBeVisible();
    await expect(panneau.getByRole("article", { name: VF42.platDessert, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le jour suivant se lit sans perdre le focus, puis « Aujourd'hui » y ramène", async ({ page }) => {
    // Arrange
    await page.goto(VF42.chemin);
    const jours = page.getByRole("navigation", { name: VF42.changerDeJour });
    await expect(jours).toBeVisible();

    // Act
    await jours.getByRole("button", { name: VF42.jourSuivant, exact: true }).click();

    // Assert
    await expect(page).toHaveURL(/jour=\d{4}-\d{2}-\d{2}/u);
    await expect(jours.getByRole("button", { name: VF42.jourSuivant, exact: true })).toBeFocused();
    await page.getByRole("tab", { name: VF42.ongletSouper, exact: true }).click();
    await expect(page.getByRole("tabpanel").getByRole("article", { name: VF42.platDiner, exact: true })).toBeVisible();
    await verifierConformite(page);
    await jours.getByRole("button", { name: VF42.aujourdhui, exact: true }).click();
    await expect(jours.getByRole("button", { name: VF42.aujourdhui, exact: true })).toHaveAttribute("aria-disabled", "true");
    await verifierSansSuperposition(page, "main");
  });
});
