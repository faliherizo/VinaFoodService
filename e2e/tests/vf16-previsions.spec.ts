import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF16 } from "../src/donnees";

/** Jour civil local à `ecart` jours d'aujourd'hui, au format des champs date. */
function jour(ecart: number): string {
  const date = new Date();
  date.setDate(date.getDate() + ecart);
  return [date.getFullYear(), date.getMonth() + 1, date.getDate()].map((partie) => String(partie).padStart(2, "0")).join("-");
}

async function afficherLeCamp(page: Page): Promise<void> {
  await page.goto(VF16.chemin);
  await page.getByLabel("Site", { exact: true }).selectOption({ label: VF16.site });
  // Le jeu de démonstration déclare son arrêt planifié de J+7 à J+9 : la période couvre deux semaines pour l'inclure.
  await page.getByLabel("Au", { exact: true }).fill(jour(14));
  await page.getByRole("button", { name: VF16.afficher }).click();
  await expect(page.getByRole("table")).toBeVisible();
}

/**
 * VF-16 — prévisions de présence expliquées (EF-55, ADR 0104) : la prévision du camp de démonstration s'affiche, chaque modale
 * ouverte est contrôlée (axe-core, débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est
 * enregistré : le jeu de démonstration suffit et le tenant ne grossit pas d'un tir à l'autre.
 */
test.describe("VF-16 — prévisions de présence", () => {
  test("le tableau des présences prévues est conforme (EF-55)", async ({ page }) => {
    // Act
    await afficherLeCamp(page);

    // Assert
    await expect(page.getByRole("button", { name: VF16.pourquoi }).first()).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("« Pourquoi ce chiffre ? » publie les facteurs et reste conforme (EF-55, ADR 0104)", async ({ page }) => {
    // Arrange
    await afficherLeCamp(page);

    // Act
    await page.getByRole("button", { name: VF16.pourquoi }).first().click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF16.pourquoi }).getByRole("table")).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la saisie du réel est conforme (EF-55)", async ({ page }) => {
    // Arrange
    await afficherLeCamp(page);

    // Act
    await page.getByRole("button", { name: VF16.saisirReel }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF16.titreSaisie })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("les facteurs du site listent l'arrêt planifié et restent conformes (EF-55)", async ({ page }) => {
    // Arrange
    await afficherLeCamp(page);

    // Act
    await page.getByRole("button", { name: VF16.facteurs, exact: true }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF16.titreFacteurs }).getByText(VF16.facteurDeclare)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("les paramètres de prévision sont conformes (EF-55)", async ({ page }) => {
    // Arrange
    await page.goto(VF16.chemin);

    // Act
    await page.getByRole("button", { name: VF16.parametres, exact: true }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF16.titreParametres })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });
});
