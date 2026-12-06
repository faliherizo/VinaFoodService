import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF13 } from "../src/donnees";

/**
 * VF-13 — journée du site et registres (EF-45, EF-46, EF-50, EF-63) : chaque écran et chaque modale du camp de démonstration
 * est contrôlé (axe-core, débordement, cibles, superposition) à chaque largeur de référence. Rien n'est enregistré : le
 * dépassement EF-63 est refusé par le serveur tant qu'il n'est pas confirmé, et l'essai revient corriger la quantité.
 */
test.describe("VF-13 — journée du site et registres", () => {
  test("la journée présente la production du repas et les surplus à utiliser en priorité (EF-45, EF-46)", async ({ page }) => {
    // Act
    await page.goto(VF13.cheminJournee);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF13.titreJournee })).toBeVisible();
    await expect(page.getByRole("table", { name: new RegExp(VF13.legendeProduction) })).toBeVisible();
    await expect(page.getByRole("region", { name: VF13.aUtiliser }).getByText(new RegExp(VF13.surplusDemo))).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("l'ajout d'un mets du bottin est conforme (EF-45)", async ({ page }) => {
    // Arrange
    await page.goto(VF13.cheminJournee);

    // Act
    await page.getByRole("button", { name: VF13.ajouterMets, exact: true }).click();

    // Assert
    await expect(page.getByRole("dialog")).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("les paramètres de production sont conformes", async ({ page }) => {
    // Arrange
    await page.goto(VF13.cheminJournee);

    // Act
    await page.getByRole("button", { name: VF13.parametres, exact: true }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF13.titreParametres })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("le registre des surplus liste le surplus du jour, à côté du registre de congélation (EF-46, EF-44)", async ({ page }) => {
    // Act
    await page.goto(VF13.cheminSurplus);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF13.titreRegistres })).toBeVisible();
    await expect(page.getByRole("tab", { name: VF13.ongletCongelation })).not.toHaveAttribute("aria-disabled", "true");
    await expect(page.getByRole("table", { name: VF13.surplusDisponibles }).getByText(VF13.surplusDemo)).toBeVisible();
    await expect(page.getByRole("form", { name: VF13.formulaireSurplus })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le registre des pertes liste les pertes du jour et sa correction est conforme (EF-50)", async ({ page }) => {
    // Arrange
    await page.goto(VF13.cheminPertes);
    await expect(page.getByRole("table", { name: VF13.pertesDuJour })).toBeVisible();

    // Act
    await page.getByRole("button", { name: new RegExp(`^${VF13.corriger}`) }).first().click();

    // Assert
    await expect(page.getByRole("dialog", { name: new RegExp(VF13.titreCorrection) })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("une perte qui dépasse la production demande confirmation, sans rien enregistrer (EF-63)", async ({ page }) => {
    // Arrange
    await page.goto(VF13.cheminPertes);
    const saisie = page.getByRole("form", { name: VF13.formulairePerte });
    await expect(saisie.getByLabel(VF13.metsPerte).locator("option").nth(1)).toBeAttached();
    await saisie.getByLabel(VF13.metsPerte).selectOption({ index: 1 });
    await saisie.getByLabel(VF13.quantitePerte).fill(VF13.quantiteExcessive);
    await saisie.getByLabel(VF13.categorie).selectOption({ index: 1 });
    await saisie.getByLabel(VF13.cause).selectOption({ index: 1 });
    await saisie.getByRole("button", { name: VF13.enregistrerPerte }).click();
    await expect(saisie.getByRole("button", { name: VF13.confirmerDepassement })).toBeVisible();
    await verifierConformite(page);

    // Act
    await saisie.getByRole("button", { name: VF13.revenir }).click();

    // Assert
    await expect(saisie.getByRole("button", { name: VF13.confirmerDepassement })).toHaveCount(0);
    await verifierSansSuperposition(page, "main");
  });
});
