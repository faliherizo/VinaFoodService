import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF45 } from "../src/donnees";

/**
 * VF-45 — changement de prestataire en cours d'exercice (EF-51, EF-53 ; ADR 0173) : part de chaque prestataire d'un site partagé et
 * écritures non attribuées, puis période de service d'un nouveau budget refusée sous son champ ; chaque état est contrôlé (axe-core,
 * débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est écrit : la consommation vient d'une route
 * simulée, la saisie est refusée par le serveur (période inversée).
 */
test.describe("VF-45 — changement de prestataire", () => {
  test.beforeEach(async ({ page }) => {
    await page.route(VF45.routeConsommation, (route) => route.fulfill({ json: VF45.consommation }));
    await page.goto(VF45.cheminBudgets);
  });

  test("la consommation présente la part de chaque prestataire et le non attribué (EF-53)", async ({ page }) => {
    // Act
    const parts = page.getByRole("table", { name: VF45.libelles.tableauParts });

    // Assert
    await expect(parts.getByRole("row", { name: new RegExp(VF45.textes.sortant, "u") })).toBeVisible();
    await expect(parts.getByText(VF45.textes.nonAttribue, { exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une période de service inversée est refusée sous son champ (EF-51)", async ({ page }) => {
    // Arrange
    await page.getByRole("button", { name: VF45.libelles.saisir, exact: true }).click();
    const modale = page.getByRole("dialog", { name: VF45.libelles.titreSaisie });
    await modale.getByLabel(VF45.libelles.du, { exact: true }).fill("2026-08-01");
    await modale.getByLabel(VF45.libelles.au, { exact: true }).fill("2026-07-01");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");

    // Act
    await modale.getByRole("button", { name: VF45.libelles.enregistrer, exact: true }).click();

    // Assert
    await expect(modale.getByLabel(VF45.libelles.du, { exact: true })).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });
});
