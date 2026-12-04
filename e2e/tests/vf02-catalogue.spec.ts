import type { Locator, Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { titreVf02, VF02 } from "../src/donnees";

const FICHE = `/approvisionnement/catalogue/${VF02.denreeId}`;
const L = VF02.libelles;
const T = VF02.titres;

/** Contrôle la modale ouverte (axe-core, débordement, cibles, superposition), puis la referme sans enregistrer. */
async function controlerPuisFermer(page: Page, modale: Locator): Promise<void> {
  await expect(modale).toBeVisible();
  await verifierConformite(page);
  await verifierSansSuperposition(page, "dialog[open]");
  await modale.getByRole("button", { name: L.fermer }).click();
  await expect(modale).toBeHidden();
}

/**
 * VF-02 — catalogue des denrées : la recherche par code produit du fournisseur, chaque onglet de la fiche et chaque modale sont
 * contrôlés à chaque largeur de référence (un projet Playwright par largeur). Rien n'est enregistré : le jeu de démonstration suffit
 * et le tenant ne grossit pas d'un tir à l'autre. Libellés et titres viennent de `donnees/vf02-catalogue.json`.
 */
test.describe("VF-02 — catalogue des denrées", () => {
  test("retrouve une denrée par le code produit de son fournisseur et annonce le résultat (EF-29)", async ({ page }) => {
    // Arrange
    await page.goto("/approvisionnement/catalogue");
    await page.getByRole("searchbox").fill(VF02.codeArticle);

    // Act
    await page.getByRole("search").getByRole("button", { name: L.rechercher }).click();

    // Assert
    await expect(page.getByRole("status").filter({ hasText: VF02.resultatRecherche })).toBeVisible();
    await expect(page.getByRole("link", { name: VF02.denree })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });

  test("la modale « Nouvelle denrée » est conforme (EF-29)", async ({ page }) => {
    // Arrange
    await page.goto("/approvisionnement/catalogue");

    // Act
    await page.getByRole("button", { name: L.nouvelleDenree }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: L.nouvelleDenree });
    await expect(modale.getByLabel(L.unitePrincipale)).toBeVisible();
    await controlerPuisFermer(page, modale);
  });

  for (const onglet of Object.values(VF02.onglets)) {
    test(`l'onglet « ${onglet} » de la fiche est conforme (EF-29, EF-30)`, async ({ page }) => {
      // Arrange
      await page.goto(FICHE);
      await expect(page.getByRole("heading", { level: 1, name: VF02.denree })).toBeVisible();

      // Act
      await page.getByRole("tab", { name: onglet }).click();

      // Assert
      await expect(page.getByRole("tab", { name: onglet })).toHaveAttribute("aria-selected", "true");
      await expect(page.getByRole("region", { name: L.allergenes })).toBeVisible();
      await verifierConformite(page);
      await verifierSansSuperposition(page);
    });
  }

  test("les modales Modifier et Retirer du catalogue sont conformes (EF-29)", async ({ page }) => {
    // Arrange
    await page.goto(FICHE);
    await page.getByRole("button", { name: L.modifier, exact: true }).click();
    await controlerPuisFermer(page, page.getByRole("dialog", { name: titreVf02(T.modifier, VF02.denree) }));

    // Act
    await page.getByRole("button", { name: L.retirerDuCatalogue }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: titreVf02(T.retirer, VF02.denree) });
    await expect(modale.getByRole("button", { name: L.retirerLaDenree })).toBeVisible();
    await controlerPuisFermer(page, modale);
  });

  test("la modale des valeurs nutritives est conforme (EF-30)", async ({ page }) => {
    // Arrange
    await page.goto(FICHE);
    await page.getByRole("tab", { name: VF02.onglets.valeurs }).click();

    // Act
    await page.getByRole("button", { name: L.definirValeurs }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: titreVf02(T.valeurs, VF02.denree) });
    await expect(modale.getByLabel(L.baseValeurs)).toBeVisible();
    await controlerPuisFermer(page, modale);
  });

  test("la modale des conversions d'unités est conforme, ligne ajoutée comprise (ADR 0103)", async ({ page }) => {
    // Arrange
    await page.goto(FICHE);
    await page.getByRole("tab", { name: VF02.onglets.conversions }).click();
    await page.getByRole("button", { name: L.modifierConversions }).click();
    const modale = page.getByRole("dialog", { name: titreVf02(T.conversions, VF02.denree) });

    // Act
    await modale.getByRole("button", { name: L.ajouterConversion }).click();

    // Assert
    await expect(modale.getByRole("group").last()).toBeVisible();
    await controlerPuisFermer(page, modale);
  });

  test("les modales d'ajout et de retrait d'un article sont conformes (EF-29)", async ({ page }) => {
    // Arrange
    await page.goto(FICHE);
    await page.getByRole("tab", { name: VF02.onglets.articles }).click();
    await page.getByRole("button", { name: L.ajouterArticle }).click();
    await controlerPuisFermer(page, page.getByRole("dialog", { name: titreVf02(T.nouvelArticle, VF02.denree) }));

    // Act
    await page.getByRole("button", { name: titreVf02(T.retirerArticle, VF02.codeArticle) }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: titreVf02(T.retirerArticle, VF02.codeArticle) });
    await expect(modale.getByRole("button", { name: L.retirerArticle, exact: true })).toBeVisible();
    await controlerPuisFermer(page, modale);
  });
});
