import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF50 } from "../src/donnees";

/**
 * VF-50 — avis d'alertes par abonnement (EF-47, ADR 0178) : section « Mes avis » de la liste des alertes, modale « M'abonner »
 * (tous mes sites, puis site par site) et abonnements des rôles dans les seuils des alertes. Chaque état est contrôlé (axe-core,
 * débordement, cibles, superposition) à chaque largeur de référence ; rien n'est enregistré.
 */
test.describe("VF-50 — abonnements et avis d'alertes", () => {
  test("la liste des alertes présente mes avis", async ({ page }) => {
    // Act
    await page.goto(VF50.chemin);

    // Assert
    await expect(page.getByRole("region", { name: VF50.mesAvis })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("« M'abonner » ouvre une modale de cases par site", async ({ page }) => {
    // Arrange
    await page.goto(VF50.chemin);

    // Act
    await page.getByRole("button", { name: VF50.abonner, exact: true }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: VF50.modale });
    await expect(modale.getByRole("group", { name: VF50.tousMesSites, exact: true })).toBeVisible();
    await expect(modale.getByRole("button", { name: VF50.enregistrer, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("la modale se ferme sans rien enregistrer", async ({ page }) => {
    // Arrange
    await page.goto(VF50.chemin);
    await page.getByRole("button", { name: VF50.abonner, exact: true }).click();
    const modale = page.getByRole("dialog", { name: VF50.modale });
    await expect(modale.getByRole("group", { name: VF50.tousMesSites, exact: true })).toBeVisible();

    // Act
    await modale.getByRole("button", { name: VF50.fermer, exact: true }).click();

    // Assert
    await expect(modale).toBeHidden();
  });

  test("les seuils des alertes présentent les abonnements par rôle", async ({ page }) => {
    // Act
    await page.goto(VF50.cheminParametres);

    // Assert
    const section = page.getByRole("region", { name: VF50.sectionRoles });
    await expect(section.getByRole("combobox", { name: VF50.role, exact: true })).toBeVisible();
    await expect(section.getByRole("group", { name: VF50.tousLesSites, exact: true })).toBeVisible();
    await expect(section.getByRole("button", { name: VF50.enregistrerRole, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
