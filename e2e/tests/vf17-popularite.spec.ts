import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF17 } from "../src/donnees";

/** Part d'un mets à la française : « Sauté de protéines : 61,8 % » (espace insécable avant le signe). */
function part(mets: string): RegExp {
  return new RegExp(`^${mets} : \\d{1,3}(,\\d)?\\s%$`);
}

async function afficherLeDinerDuCamp(page: Page): Promise<void> {
  await page.goto(VF17.chemin);
  await page.getByLabel("Site", { exact: true }).selectOption({ label: VF17.site });
  await page.getByLabel("Repas", { exact: true }).selectOption({ label: VF17.repas });
  await page.getByRole("button", { name: VF17.afficher }).click();
}

/**
 * VF-17 — popularité relative expliquée (EF-23, EF-24, ADR 0104) : la carte des recommandations, la modale des paramètres et la
 * popularité prévue du cycle d'hiver sont contrôlées (axe-core, débordement, cibles ≥ 44 px, superposition) à chaque largeur de
 * référence. Rien n'est enregistré : le jeu de démonstration suffit et le tenant ne grossit pas d'un tir à l'autre.
 */
test.describe("VF-17 — popularité relative", () => {
  test("la carte de popularité publie ses parts et ses facteurs, et reste conforme (EF-23)", async ({ page }) => {
    // Act
    await afficherLeDinerDuCamp(page);

    // Assert
    const carte = page.getByRole("region", { name: VF17.titreCarte });
    await expect(carte.getByRole("figure")).toBeVisible();
    await expect(carte.getByRole("heading", { name: VF17.facteurs, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("les paramètres de la popularité sont conformes (EF-23)", async ({ page }) => {
    // Arrange
    await page.goto(VF17.chemin);

    // Act
    await page.getByRole("button", { name: VF17.parametres, exact: true }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF17.parametres })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la grille du cycle affiche la popularité prévue de chaque mets typé (EF-24)", async ({ page }) => {
    // Act
    await page.goto(`/planification/cycles/${VF17.cycleId}`);

    // Assert
    await expect(page.locator(".popularite-mets").first()).toContainText("%");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la modale du repas explique la popularité prévue et reste conforme (EF-24, ADR 0104)", async ({ page }) => {
    // Arrange
    await page.goto(`/planification/cycles/${VF17.cycleId}`);

    // Act
    await page.getByRole("button", { name: VF17.composer }).click();

    // Assert
    const section = page.getByRole("dialog", { name: VF17.titreChoix }).getByRole("region", { name: VF17.sectionPopularite });
    await expect(section.getByText(part(VF17.metsPopulaire))).toBeVisible();
    await expect(section.getByText(part(VF17.metsMoinsPopulaire))).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });
});
