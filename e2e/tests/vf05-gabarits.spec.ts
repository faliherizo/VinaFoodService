import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF04, VF05 } from "../src/donnees";

const SAUTE = `/planification/recettes/${VF05.sauteId}`;
const BROUILLON_POUDING = `/planification/recettes/${VF04.poudingId}/brouillon`;
const L = VF05.libelles;
const X = VF05.textes;

/** Contrôle la page entière : axe-core, débordement horizontal, cibles et superposition. */
async function controlerPage(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

async function ouvrirGabarit(page: Page): Promise<void> {
  await page.goto(SAUTE);
  await expect(page.getByText(X.gabarit, { exact: true })).toBeVisible();
}

/**
 * VF-05 — gabarits et composantes substituables (EF-02) : la fiche du gabarit de démonstration propose, à sa composante, la denrée
 * prévue puis ses substituts ; la variante au tofu relit la version (quantité, allergènes) sans modifier la recette. Contrôlé à
 * chaque largeur de référence ; rien n'est écrit. Libellés et données viennent de `donnees/vf05-gabarits.json`.
 */
test.describe("VF-05 — gabarits", () => {
  test("la fiche d'un gabarit présente la catégorie et les choix de la composante, la denrée prévue d'abord (EF-02)", async ({ page }) => {
    // Act
    await ouvrirGabarit(page);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF05.saute })).toBeVisible();
    await expect(page.getByText(VF05.categorie)).toBeVisible();
    await expect(page.getByRole("combobox", { name: L.choix }).locator("option")).toHaveText(VF05.options);
    await controlerPage(page);
  });

  test("la variante au tofu recalcule la quantité et les allergènes, annoncée, sans modifier la recette (EF-02)", async ({ page }) => {
    // Arrange
    await ouvrirGabarit(page);

    // Act
    await page.getByRole("combobox", { name: L.choix }).selectOption(VF05.tofuId);

    // Assert
    await expect(page.getByRole("status").filter({ hasText: X.variante })).toBeVisible();
    await expect(page.getByText(X.soja)).toBeVisible();
    await expect(page.getByRole("row").nth(1)).toContainText(X.quantiteTofu);
    await expect(page.getByRole("button", { name: L.revenir })).toBeVisible();
    await controlerPage(page);
  });

  test("le retour à la recette prévue rend la lecture du gabarit (EF-02)", async ({ page }) => {
    // Arrange
    await ouvrirGabarit(page);
    await page.getByRole("combobox", { name: L.choix }).selectOption(VF05.dindeId);
    const revenir = page.getByRole("button", { name: L.revenir });
    await expect(revenir).toBeVisible();

    // Act
    await revenir.click();

    // Assert
    await expect(revenir).toBeHidden();
    await expect(page.getByRole("heading", { level: 2, name: L.titreIngredients })).toBeFocused();
    await expect(page.getByRole("combobox", { name: L.choix })).toHaveValue(VF05.pouletId);
    await expect(page.getByText(X.soja)).toBeHidden();
  });

  test("« Revenir à la recette prévue » reste conforme au focus clavier", async ({ page }) => {
    // Arrange
    await ouvrirGabarit(page);
    await page.getByRole("combobox", { name: L.choix }).selectOption(VF05.tofuId);
    const revenir = page.getByRole("button", { name: L.revenir });
    await expect(revenir).toBeVisible();

    // Act
    await revenir.focus();

    // Assert
    await verifierConformite(page);
  });

  test("le brouillon reste conforme avec un substitut ajouté à un ingrédient (EF-02)", async ({ page }) => {
    // Le formulaire complet du brouillon est le plus long de l'application : axe-core et le contrôle de superposition y
    // dépassent 30 s quand les 4 largeurs tournent en parallèle.
    test.slow();

    // Arrange
    await page.goto(BROUILLON_POUDING);
    const ajouter = page.getByRole("button", { name: L.ajouterSubstitut });
    await expect(ajouter).toBeVisible();

    // Act
    await ajouter.click();

    // Assert
    await expect(page.getByRole("group", { name: L.substitut1 })).toBeVisible();
    await controlerPage(page);
  });

  test("le brouillon affiche le refus d'un substitut sans denrée, sans rien enregistrer (EF-02)", async ({ page }) => {
    // Le formulaire complet du brouillon est le plus long de l'application : axe-core et le contrôle de superposition y
    // dépassent 30 s quand les 4 largeurs tournent en parallèle.
    test.slow();

    // Arrange
    await page.goto(BROUILLON_POUDING);
    await page.getByRole("button", { name: L.ajouterSubstitut }).click();

    // Act
    await page.getByRole("button", { name: VF04.libelles.enregistrerBrouillon, exact: true }).click();

    // Assert
    await expect(page.getByText(X.substitutInconnu).first()).toBeVisible();
    await controlerPage(page);
  });
});
