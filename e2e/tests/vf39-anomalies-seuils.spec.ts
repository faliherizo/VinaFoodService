import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF39 } from "../src/donnees";

/**
 * VF-39 — seuils des anomalies (EF-63, maquette 24) : onglet des journaux et anomalies, un réglage par contrôle de cohérence, refus
 * d'une tolérance hors bornes relié à son champ. Rien n'est enregistré : les paramètres du tenant restent intacts d'un tir à l'autre.
 * Chaque état est contrôlé (axe-core, débordement, cibles, superposition) à chaque largeur de référence.
 */
test.describe("VF-39 — seuils des anomalies", () => {
  test("les seuils s'ouvrent sous les onglets des journaux, un réglage par contrôle", async ({ page }) => {
    // Act
    await page.goto(VF39.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF39.titre })).toBeVisible();
    const onglets = page.getByRole("navigation", { name: VF39.onglets });
    await expect(onglets.getByRole("link", { name: VF39.onglet })).toHaveAttribute("aria-current", "page");
    for (const controle of VF39.controles) {
      await expect(page.getByRole("group", { name: controle })).toBeVisible();
    }
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une tolérance hors bornes est refusée et reliée à son champ", async ({ page }) => {
    // Arrange
    await page.goto(VF39.chemin);
    const tolerance = page.getByRole("group", { name: VF39.controlePrix }).getByLabel(VF39.tolerance);
    await tolerance.fill(VF39.toleranceHorsBornes);

    // Act
    await page.getByRole("button", { name: VF39.enregistrer }).click();

    // Assert
    await expect(page.getByRole("group", { name: VF39.controlePrix }).getByText(VF39.erreurSeuil)).toBeVisible();
    await expect(tolerance).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
