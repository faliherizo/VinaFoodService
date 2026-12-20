import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF53 } from "../src/donnees";

/**
 * VF-53 — la réception de la commande de démonstration présente l'avis de livraison du fournisseur (EF-41) : numéro, réception,
 * écarts à la commande et rappel que rien n'est enregistré sans saisie. Contrôlée (axe-core, débordement, superposition, cibles)
 * à chaque largeur de référence. Lecture seule : la réception reste à réceptionner d'un tir à l'autre ; la proposition dans la
 * modale du constat est éprouvée par les essais du client (`PageReception.test.tsx`) et le scénario BDD 69.
 */
test.describe("VF-53 — réception pré-remplie par l'avis de livraison", () => {
  test("la réception présente l'avis du fournisseur de la commande (EF-41, EF-39)", async ({ page }) => {
    // Act
    await page.goto(VF53.receptionChemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF53.commande })).toBeVisible();
    const avis = page.getByRole("region", { name: VF53.titreAvis, exact: true });
    await expect(avis).toContainText(VF53.avis);
    await expect(avis).toContainText(VF53.aide);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("les commandes de la réception restent des cibles de tablette avec l'avis affiché", async ({ page }) => {
    // Arrange
    await page.goto(VF53.receptionChemin);
    await expect(page.getByRole("region", { name: VF53.titreAvis, exact: true })).toBeVisible();

    // Act
    const hauteurs = await page.locator("main.page-reception").locator("button, a.bouton, input:not([type=checkbox]), select")
      .evaluateAll((elements) => elements.filter((element) => element.getClientRects().length > 0)
        .map((element) => Math.round(element.getBoundingClientRect().height)));

    // Assert
    expect(hauteurs.length).toBeGreaterThan(0);
    expect(hauteurs.filter((hauteur) => hauteur < Number(VF53.cibleTablette))).toEqual([]);
  });
});
