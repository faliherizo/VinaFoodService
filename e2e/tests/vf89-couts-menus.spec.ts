import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF08, VF89 } from "../src/donnees";

const CYCLE = `/planification/cycles/${VF08.cycleId}`;
const L = VF89.libelles;
const X = VF89.textes;

/** Contrôle la page entière : axe-core, débordement horizontal, cibles et superposition. */
async function controlerPage(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

/**
 * VF-89 — coûts des menus (EF-11) au camp de démonstration. Les montants dépendent des prix du jour : seuls les libellés sont
 * vérifiés ici ; la variante servie, son coût et la pondération le sont par les scénarios API d'EF-11. Rien n'est écrit.
 */
test.describe("VF-89 — coûts des menus", () => {
  test("la grille du cycle montre à la demande le coût par portion de chaque plat (EF-11)", async ({ page }) => {
    // Arrange
    await page.goto(CYCLE);
    await expect(page.getByRole("region", { name: VF08.coutTitre })).toContainText(X.ponderation);
    const caseCouts = page.getByRole("checkbox", { name: L.coutsParPlat });

    // Act
    await caseCouts.setChecked(true);

    // Assert
    await expect(caseCouts).toBeChecked();
    await expect(page.getByRole("table").first()).toContainText(L.coutParPortion);
    await controlerPage(page);
  });

  test("la modale du choix du repas présente les variantes servies d'un gabarit ajouté, sans enregistrer (EF-02, EF-11)", async ({ page }) => {
    // Arrange
    await page.goto(CYCLE);
    await page.getByRole("button", { name: VF08.composer }).click();
    const modale = page.getByRole("dialog", { name: VF08.titreChoix });
    await modale.getByRole("combobox", { name: L.typePlat }).selectOption({ label: X.casserole });

    // Act
    await modale.getByRole("button", { name: L.ajouterGabarit, exact: true }).click();

    // Assert
    const section = modale.getByRole("region", { name: L.variantes });
    await expect(section.getByRole("group", { name: X.gabarit })).toBeVisible();
    await expect(section.getByRole("combobox", { name: L.composanteProteine })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("l'écran des règles présente la stratégie du coût par convive (EF-11)", async ({ page }) => {
    // Arrange
    const chemin = VF08.reglesChemin;

    // Act
    await page.goto(chemin);

    // Assert
    const carte = page.getByRole("region", { name: L.carteCoutConvive, exact: true });
    await expect(carte.getByRole("combobox", { name: L.strategie })).toBeVisible();
    await expect(carte.getByRole("combobox", { name: L.strategie })).toContainText(X.partsEgales);
    await controlerPage(page);
  });
});
