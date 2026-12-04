import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF07 } from "../src/donnees";

/**
 * VF-07 — contingents, cédules et cycles de menus : chaque modale ouverte est contrôlée (axe-core, débordement, cibles ≥ 44 px,
 * superposition) à chaque largeur de référence (un projet Playwright par largeur). Rien n'est enregistré : le jeu de
 * démonstration suffit et le tenant ne grossit pas d'un tir à l'autre.
 */
test.describe("VF-07 — contingents, cédules et cycles de menus", () => {
  test("la modale « Nouveau contingent » est conforme (EF-17)", async ({ page }) => {
    // Arrange
    await page.goto("/planification/contingents");

    // Act
    await page.getByRole("button", { name: "Nouveau contingent" }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: "Nouveau contingent" })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la modale de cédule d'un contingent est conforme (EF-17)", async ({ page }) => {
    // Arrange
    await page.goto("/planification/contingents");

    // Act
    await page.getByRole("button", { name: `Ajouter une cédule à ${VF07.contingent}` }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: `Nouvelle cédule de ${VF07.contingent}` })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la modale « Nouveau cycle » publie la durée proposée et reste conforme (EF-17)", async ({ page }) => {
    // Arrange
    await page.goto("/planification/cycles");
    await page.getByRole("button", { name: "Nouveau cycle" }).click();
    const modale = page.getByRole("dialog", { name: "Nouveau cycle de menus" });
    await modale.getByLabel("Site").selectOption({ label: VF07.site });

    // Act
    await modale.getByLabel("Premier jour").fill(VF07.debut);

    // Assert
    await expect(modale.getByText(VF07.dureeProposee)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la modale des journées d'exception est conforme (EF-19)", async ({ page }) => {
    // Arrange
    await page.goto("/planification/cycles");

    // Act
    await page.getByRole("button", { name: `Journées d'exception de ${VF07.cycle}` }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: `Journées d'exception de ${VF07.cycle}` });
    await expect(modale.getByText(new RegExp(`^${VF07.exception} : `))).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la modale du calendrier est conforme (EF-17, EF-19)", async ({ page }) => {
    // Arrange
    await page.goto("/planification/cycles");

    // Act
    await page.getByRole("button", { name: `Calendrier de ${VF07.cycle}` }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: `Calendrier de ${VF07.cycle}` }).getByRole("table")).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });
});
