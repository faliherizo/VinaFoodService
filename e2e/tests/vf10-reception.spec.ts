import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF10 } from "../src/donnees";

/** Hauteur des commandes de la réception : la tablette est tenue au quai, cibles d'au moins 56 px (maquette 13). */
async function verifierCiblesTablette(page: Page): Promise<void> {
  const hauteurs = await page.locator("main.page-reception").locator("button, a.bouton, input:not([type=checkbox]), select")
    .evaluateAll((elements) => elements.filter((element) => element.getClientRects().length > 0)
      .map((element) => Math.round(element.getBoundingClientRect().height)));
  expect(hauteurs.length).toBeGreaterThan(0);
  expect(hauteurs.filter((hauteur) => hauteur < Number(VF10.cibleTablette))).toEqual([]);
}

/**
 * VF-10 — réception des commandes : la liste et la réception à son étape du bon sont contrôlées (axe-core, débordement, cibles,
 * superposition) à chaque largeur de référence. Rien n'est enregistré : la commande de démonstration reste à réceptionner d'un tir
 * à l'autre ; seul un bon incomplet est envoyé, et refusé.
 */
test.describe("VF-10 — réception des commandes", () => {
  test("la liste des réceptions est conforme et mène à la commande envoyée (EF-39)", async ({ page }) => {
    // Act
    await page.goto(VF10.listeChemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF10.titreListe })).toBeVisible();
    const tableau = page.getByRole("table", { name: VF10.legendeListe });
    await expect(tableau.getByRole("row", { name: new RegExp(VF10.envoyee) })).toContainText(VF10.aRecevoir);
    await expect(tableau.getByRole("link", { name: VF10.envoyee })).toHaveAttribute("href", `${VF10.listeChemin}/${VF10.envoyeeId}`);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la réception s'ouvre sur l'étape du bon, aux cibles de tablette (EF-39)", async ({ page }) => {
    // Act
    await page.goto(`${VF10.listeChemin}/${VF10.envoyeeId}`);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF10.envoyee })).toBeVisible();
    // À 390 px, la liste des étapes est masquée au profit de « Étape n sur 4 » : l'étape courante se compte dans le DOM.
    await expect(page.getByRole("navigation", { name: VF10.etapes }).locator("li[aria-current=step]")).toHaveCount(1);
    await expect(page.getByRole("link", { name: VF10.terminerPlusTard })).toHaveAttribute("href", VF10.listeChemin);
    await verifierCiblesTablette(page);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("un bon incomplet est refusé sous chacun de ses champs (EF-39)", async ({ page }) => {
    // Arrange
    await page.goto(`${VF10.listeChemin}/${VF10.envoyeeId}`);

    // Act
    await page.getByRole("button", { name: VF10.commencer }).click();

    // Assert
    await expect(page.getByText(VF10.erreurBon)).toBeVisible();
    await expect(page.getByText(VF10.erreurLivraison)).toBeVisible();
    await verifierCiblesTablette(page);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une commande non envoyée n'a pas de réception", async ({ page }) => {
    // Act
    await page.goto(`${VF10.listeChemin}/${VF10.brouillonId}`);

    // Assert
    await expect(page.getByRole("alert")).toContainText(VF10.introuvable);
    await verifierConformite(page);
  });
});
