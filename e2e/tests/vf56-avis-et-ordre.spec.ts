import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF56 } from "../src/donnees";

/**
 * VF-56 — compteur des avis non lus dans l'en-tête (EF-47, ADR 0184) et ordre des indicateurs d'un profil (EF-60). Le compteur est
 * un lien vers « Mes avis », dans une région polie ; la modale « Nouveau profil » ordonne les indicateurs cochés par « Monter » et
 * « Descendre », au clavier, en annonçant chaque déplacement. Chaque état est contrôlé (axe-core, débordement, cibles, superposition)
 * à chaque largeur de référence ; rien n'est enregistré.
 */
test.describe("VF-56 — compteur des avis et ordre des indicateurs", () => {
  test("l'en-tête compte mes avis non lus, sans recouvrir ses autres commandes", async ({ page }) => {
    // Act
    await page.goto(VF56.chemin);

    // Assert
    const compteur = page.locator("header.bandeau").getByRole("link", { name: new RegExp(VF56.compteur, "u") });
    await expect(compteur).toBeVisible();
    await expect(compteur).toHaveAttribute("href", VF56.cheminAvis);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "header");
  });

  test("le compteur mène à « Mes avis » et y place le focus", async ({ page }) => {
    // Arrange
    await page.goto(VF56.chemin);

    // Act
    await page.locator("header.bandeau").getByRole("link", { name: new RegExp(VF56.compteur, "u") }).click();

    // Assert
    await expect(page.getByRole("heading", { level: 2, name: VF56.mesAvis, exact: true })).toBeFocused();
    await verifierConformite(page);
  });

  test("la modale d'un profil ordonne les indicateurs au clavier", async ({ page }) => {
    // Arrange
    await page.goto(VF56.cheminProfils);
    await page.getByRole("region", { name: VF56.sectionProfils }).getByRole("button", { name: VF56.nouveau, exact: true }).click();
    const groupe = page.getByRole("dialog", { name: VF56.nouveau }).getByRole("group", { name: VF56.indicateurs, exact: true });
    await groupe.getByRole("checkbox", { name: VF56.premier, exact: true }).click();
    await groupe.getByRole("checkbox", { name: VF56.second, exact: true }).click();
    await groupe.getByRole("button", { name: VF56.monterSecond, exact: true }).focus();

    // Act
    await page.keyboard.press("Enter");

    // Assert
    await expect(groupe.getByRole("button", { name: VF56.descendreSecond, exact: true })).toBeFocused();
    await expect(groupe.getByText(VF56.annonce)).toBeAttached();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });
});
