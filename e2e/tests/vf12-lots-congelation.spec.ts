import type { Page } from "../src/session";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF12 } from "../src/donnees";

async function ouvrirLots(page: Page): Promise<void> {
  await page.goto(VF12.chemin);
  await page.getByLabel(VF12.libelles.choixSite, { exact: true }).selectOption({ label: VF12.site });
  await page.getByRole("tab", { name: VF12.libelles.ongletLots }).click();
}

/**
 * VF-12 — lots et péremption, registre de congélation (EF-34, EF-44) : chaque état de l'onglet des lots, de la modale d'inscription,
 * du registre de congélation et de la modale de retrait est contrôlé (axe-core, débordement, cibles ≥ 44 px, superposition) à
 * chaque largeur de référence. Rien n'est enregistré : les saisies envoyées sont refusées par le serveur.
 */
test.describe("VF-12 — lots, péremption et registre de congélation", () => {
  test("l'onglet des lots montre chaque lot du site du premier périmé au dernier (EF-34)", async ({ page }) => {
    // Act
    await ouvrirLots(page);

    // Assert
    await expect(page.getByRole("table", { name: VF12.libelles.lots })).toContainText(VF12.lotDemo);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le filtre ne garde que les lots qui approchent de leur péremption (EF-34)", async ({ page }) => {
    // Arrange
    await ouvrirLots(page);

    // Act
    await page.getByRole("checkbox", { name: VF12.libelles.aEcheance }).check();

    // Assert
    await expect(page.getByRole("table", { name: VF12.libelles.lots })).toContainText(VF12.lotDemo);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("l'inscription d'un lot sans péremption est refusée sous son champ (EF-34)", async ({ page }) => {
    // Arrange
    await page.goto(VF12.chemin);
    await page.getByLabel(VF12.libelles.choixSite, { exact: true }).selectOption({ label: VF12.site });
    await page.getByRole("button", { name: VF12.libelles.inscrireLot, exact: true }).click();
    const modale = page.getByRole("dialog", { name: VF12.libelles.titreLot });

    // Act
    await modale.getByRole("button", { name: VF12.libelles.enregistrerLot }).click();

    // Assert
    await expect(modale.getByText(VF12.textes.peremptionRequise)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("le registre de congélation montre ce qui reste au congélateur et le formulaire (EF-44)", async ({ page }) => {
    // Act
    await page.goto(VF12.cheminCongelation);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF12.libelles.titreRegistres })).toBeVisible();
    await expect(page.getByRole("tab", { name: VF12.libelles.ongletCongelation })).toHaveAttribute("aria-selected", "true");
    await expect(page.getByRole("table", { name: VF12.libelles.registre })).toContainText(VF12.surplusCongele);
    await expect(page.getByRole("form", { name: VF12.libelles.formulaire }).locator("output")).toContainText(VF12.textes.limiteInconnue);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la date limite se calcule dès la durée choisie, sans être saisie (EF-44)", async ({ page }) => {
    // Arrange
    await page.goto(VF12.cheminCongelation);
    const formulaire = page.getByRole("form", { name: VF12.libelles.formulaire });

    // Act
    await formulaire.getByLabel(VF12.libelles.duree).selectOption({ label: VF12.duree });

    // Assert
    await expect(formulaire.locator("output")).not.toContainText(VF12.textes.limiteInconnue);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une congélation incomplète est refusée champ par champ (EF-44)", async ({ page }) => {
    // Arrange
    await page.goto(VF12.cheminCongelation);
    const formulaire = page.getByRole("form", { name: VF12.libelles.formulaire });

    // Act
    await formulaire.getByRole("button", { name: VF12.libelles.enregistrer }).click();

    // Assert
    await expect(formulaire.locator("[aria-invalid='true']").first()).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("tout le registre comprend les produits sortis (EF-44)", async ({ page }) => {
    // Arrange
    await page.goto(VF12.cheminCongelation);

    // Act
    await page.getByRole("checkbox", { name: VF12.libelles.tout }).check();

    // Assert
    await expect(page.getByRole("table", { name: VF12.libelles.registre })).toContainText(VF12.surplusCongele);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("un retrait au-delà de ce qui reste est refusé dans sa modale (EF-44)", async ({ page }) => {
    // Arrange
    await page.goto(VF12.cheminCongelation);
    await page.getByRole("button", { name: VF12.libelles.sortir }).click();
    const modale = page.getByRole("dialog", { name: VF12.libelles.titreRetrait });
    await modale.getByLabel(VF12.libelles.portionsSorties).fill(VF12.quantiteExcessive);

    // Act
    await modale.getByRole("button", { name: VF12.libelles.enregistrerRetrait }).click();

    // Assert
    await expect(modale.getByText(VF12.textes.quantiteDepassee)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });
});
