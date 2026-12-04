import { expect, test, type Page } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF32 } from "../src/donnees";

const { attendus } = VF32;

async function afficher(page: Page, periode: { readonly du: string; readonly au: string }): Promise<void> {
  await page.getByLabel(attendus.du, { exact: true }).fill(periode.du);
  await page.getByLabel(attendus.au, { exact: true }).fill(periode.au);
  await page.getByRole("button", { name: attendus.afficher }).click();
}

/**
 * VF-32 — licences et utilisation (ENF-16, ADR 0114) : chaque état de l'écran (chargé, vide, erreur) est contrôlé (axe-core,
 * débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence. Lecture seule : rien n'est enregistré.
 */
test.describe("VF-32 — licences historisées", () => {
  test("l'historique du tenant est conforme, dernier relevé en tête (ENF-16)", async ({ page }) => {
    // Act
    await page.goto(VF32.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF32.titre })).toBeVisible();
    await expect(page.getByRole("heading", { level: 2, name: new RegExp(attendus.dernier) })).toBeVisible();
    await expect(page.getByRole("table", { name: attendus.tableau }).getByRole("rowheader").first()).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une période sans relevé l'annonce (ENF-16)", async ({ page }) => {
    // Arrange
    await page.goto(VF32.chemin);
    await expect(page.getByRole("table", { name: attendus.tableau })).toBeVisible();

    // Act
    await afficher(page, VF32.periodeVide);

    // Assert
    await expect(page.getByText(attendus.aucun)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une période inversée dit quoi corriger (ENF-16)", async ({ page }) => {
    // Arrange
    await page.goto(VF32.chemin);
    await expect(page.getByRole("table", { name: attendus.tableau })).toBeVisible();

    // Act
    await afficher(page, VF32.periodeInversee);

    // Assert
    await expect(page.getByText(attendus.inverse)).toBeVisible();
    await expect(page.getByLabel(attendus.du, { exact: true })).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
