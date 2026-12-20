import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF52 } from "../src/donnees";

/**
 * VF-52 — profils de composition du tableau de bord (EF-60, ADR 0180) : section « Profils du tableau de bord » de l'écran
 * d'administration, modale « Nouveau profil » (nom, priorité, rôles, indicateurs), erreur affichée sous le champ, et carte du
 * budget au tableau de bord. Chaque état est contrôlé (axe-core, débordement, cibles, superposition) à chaque largeur de
 * référence ; rien n'est enregistré : l'administratrice de démonstration garde la composition du tenant (MT-06).
 */
test.describe("VF-52 — profils de composition du tableau de bord", () => {
  test("l'écran d'administration présente les profils du tenant", async ({ page }) => {
    // Act
    await page.goto(VF52.chemin);

    // Assert
    const section = page.getByRole("region", { name: VF52.sectionProfils });
    await expect(section.getByRole("button", { name: VF52.nouveau, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("« Nouveau profil » ouvre une modale de champs et de cases", async ({ page }) => {
    // Arrange
    await page.goto(VF52.chemin);

    // Act
    await page.getByRole("region", { name: VF52.sectionProfils }).getByRole("button", { name: VF52.nouveau, exact: true }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: VF52.nouveau });
    await expect(modale.getByLabel(VF52.nom, { exact: true })).toBeVisible();
    await expect(modale.getByRole("group", { name: VF52.roles, exact: true })).toBeVisible();
    await expect(modale.getByRole("group", { name: VF52.indicateurs, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("un profil sans nom est refusé, l'erreur dite sous le champ", async ({ page }) => {
    // Arrange
    await page.goto(VF52.chemin);
    await page.getByRole("region", { name: VF52.sectionProfils }).getByRole("button", { name: VF52.nouveau, exact: true }).click();
    const modale = page.getByRole("dialog", { name: VF52.nouveau });

    // Act
    await modale.getByRole("button", { name: VF52.enregistrer, exact: true }).click();

    // Assert
    await expect(modale.getByText(VF52.erreurNom)).toBeVisible();
    await expect(modale.getByLabel(VF52.nom, { exact: true })).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("la modale se ferme sans rien enregistrer", async ({ page }) => {
    // Arrange
    await page.goto(VF52.chemin);
    await page.getByRole("region", { name: VF52.sectionProfils }).getByRole("button", { name: VF52.nouveau, exact: true }).click();
    const modale = page.getByRole("dialog", { name: VF52.nouveau });
    await expect(modale.getByLabel(VF52.nom, { exact: true })).toBeVisible();

    // Act
    await modale.getByRole("button", { name: VF52.fermer, exact: true }).click();

    // Assert
    await expect(modale).toBeHidden();
  });
});
