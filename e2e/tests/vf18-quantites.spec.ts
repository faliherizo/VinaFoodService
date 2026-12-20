import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF18 } from "../src/donnees";

/** Prévisions du jour servi par le cycle approuvé, puis les quantités de son souper. */
async function quantitesDuSouper(page: Page): Promise<void> {
  await page.goto(VF18.chemin);
  await page.getByLabel("Site", { exact: true }).selectOption({ label: VF18.site });
  await page.getByLabel("Du", { exact: true }).fill(VF18.jourMenuApprouve);
  await page.getByLabel("Au", { exact: true }).fill(VF18.jourMenuApprouve);
  await page.getByRole("button", { name: VF18.afficher }).click();
  await page.getByRole("button", { name: VF18.quantitesDuSouper }).click();
}

/**
 * VF-18 — quantités recommandées par mets, expliquées (EF-25, EF-64, ADR 0104, 0138) : la section « Quantités recommandées » de
 * l'écran des prévisions, la modale des facteurs, la modale des paramètres et la colonne « Recommandé » de « Ma journée » sont
 * contrôlées (axe-core, débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est enregistré : le
 * pré-remplissage ne modifie que la saisie à l'écran.
 */
test.describe("VF-18 — quantités recommandées", () => {
  test("les quantités du souper sont expliquées par leurs facteurs et restent conformes (EF-25, EF-64)", async ({ page }) => {
    // Arrange
    await quantitesDuSouper(page);
    const tableau = page.getByRole("table", { name: VF18.tableauQuantites });
    await expect(tableau).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");

    // Act
    await tableau.getByRole("button", { name: new RegExp(`^${VF18.pourquoi}`) }).first().click();

    // Assert
    await expect(page.getByRole("dialog").getByRole("table", { name: VF18.titreFacteurs })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("les paramètres des quantités sont conformes (EF-25)", async ({ page }) => {
    // Arrange
    await page.goto(VF18.chemin);

    // Act
    await page.getByRole("button", { name: VF18.parametres, exact: true }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF18.parametres })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("« Ma journée » pré-remplit la production avec le recommandé, expliqué (EF-25, EF-64)", async ({ page }) => {
    // Arrange
    await page.goto(VF18.journee);
    await expect(page.getByRole("heading", { name: new RegExp(`^${VF18.presences}`) })).toBeVisible();

    // Act
    await page.getByRole("button", { name: VF18.preRemplir }).click();

    // Assert
    // À 390 px, l'en-tête du tableau est masqué visuellement (chaque cellule écrit le sien, data-libelle) mais reste exposé aux
    // technologies d'assistance : sa présence dans l'arbre d'accessibilité vaut à toutes les largeurs.
    await expect(page.getByRole("columnheader", { name: VF18.colonne })).toBeAttached();
    await expect(page.getByRole("button", { name: new RegExp(`^${VF18.pourquoi}`) }).first()).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
