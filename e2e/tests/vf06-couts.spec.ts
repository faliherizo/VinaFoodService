import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF06 } from "../src/donnees";

const L = VF06.libelles;
const X = VF06.textes;

/** Contrôle la page entière : axe-core, débordement horizontal, cibles et superposition. */
async function controlerPage(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

/** Une modale ouverte recouvre la page par construction : seul son contenu est comparé pour la superposition. */
async function controlerModale(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page, "dialog[open]");
}

/** Coûts du camp à la date des prix de la démonstration : la date est figée pour que les montants attendus ne vieillissent pas. */
async function ouvrirCoutsDuCamp(page: Page): Promise<void> {
  await page.goto(VF06.chemin);
  await expect(page.getByRole("heading", { level: 1, name: X.titre })).toBeVisible();
  await page.getByLabel(L.site, { exact: true }).selectOption({ label: VF06.site });
  await page.getByLabel(L.date).fill(VF06.date);
  await expect(page.getByRole("table", { name: L.tableau })).toBeVisible();
}

function rangee(page: Page, recette: string) {
  return page.getByRole("table", { name: L.tableau }).getByRole("row").filter({ has: page.getByRole("rowheader", { name: recette }) });
}

/**
 * VF-06 — coût de revient (EF-08, EF-10, EF-12) : au camp de démonstration, le sauté est chiffré au complet et classé neutre ;
 * le poulet à la crème est partiel (farine sans prix au site), lu « au moins » et non classé ; le détail nomme l'offre retenue ;
 * les bornes refusent un ordre inversé sans rien enregistrer. Contrôlé à chaque largeur de référence. Données :
 * `donnees/vf06-couts.json`.
 */
test.describe("VF-06 — coût de revient", () => {
  test("avant le choix d'un site, l'écran invite à le choisir et reste conforme", async ({ page }) => {
    // Act
    await page.goto(VF06.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: X.titre })).toBeVisible();
    await expect(page.getByRole("region", { name: L.carte })).toContainText(X.bornesCasserole);
    await controlerPage(page);
  });

  test("le coût d'une recette et de sa portion est calculé au prix du fournisseur du site, et classé (EF-08, EF-10, EF-12)", async ({ page }) => {
    // Act
    await ouvrirCoutsDuCamp(page);

    // Assert
    const saute = rangee(page, VF06.saute);
    await expect(saute).toContainText(X.portionSaute);
    await expect(saute).toContainText(X.neutre);
    await controlerPage(page);
  });

  test("un ingrédient sans prix rend le coût partiel : jamais compté à 0 $, ni classé (EF-08)", async ({ page }) => {
    // Act
    await ouvrirCoutsDuCamp(page);

    // Assert
    const creme = rangee(page, VF06.creme);
    await expect(page.getByText(X.bandeau)).toBeVisible();
    // Aucune colonne masquée, même à 390 px (tableau empilé, 1.4.10) : le coût partiel et le lien de la farine se voient.
    await expect(creme.locator("td").filter({ hasText: X.partielCreme })).toBeVisible();
    await expect(creme.locator(`a[href$="${VF06.farineId}"]`)).toHaveText(L.farineSansPrix);
    await expect(creme.locator(`a[href$="${VF06.farineId}"]`)).toBeVisible();
    await expect(creme).toContainText(X.nonClasse);
  });

  test("un site qu'aucun contrat ne dessert n'est pas chiffré, et l'écran le dit (EF-10)", async ({ page }) => {
    // Arrange
    await page.goto(VF06.chemin);
    await expect(page.getByRole("heading", { level: 1, name: X.titre })).toBeVisible();

    // Act
    await page.getByLabel(L.site, { exact: true }).selectOption({ label: VF06.siteSansContrat });

    // Assert
    await expect(page.getByText(X.aucunContrat)).toBeVisible();
    await expect(page.getByRole("table", { name: L.tableau })).toHaveCount(0);
    await controlerPage(page);
  });

  test("le détail du coût nomme, par ingrédient, l'offre retenue et le coût (EF-10)", async ({ page }) => {
    // Arrange
    await ouvrirCoutsDuCamp(page);

    // Act
    await page.getByRole("button", { name: L.detailSaute }).click();

    // Assert
    const modale = page.getByRole("dialog");
    await expect(modale).toContainText(X.coutSaute);
    await expect(modale.getByRole("table")).toBeVisible();
    await controlerModale(page);
  });

  test("le détail d'un coût partiel l'annonce comme tel", async ({ page }) => {
    // Arrange
    await ouvrirCoutsDuCamp(page);

    // Act
    await rangee(page, VF06.creme).getByRole("button").click();

    // Assert
    await expect(page.getByRole("dialog", { name: L.detailCreme })).toContainText(X.detailPartiel);
  });

  test("les bornes refusent un ordre inversé, en nommant le champ, sans rien enregistrer (EF-12)", async ({ page }) => {
    // Arrange
    await page.goto(VF06.chemin);
    await page.getByRole("button", { name: L.modifierBornes }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel(L.borneBasse).fill("2,00");
    await modale.getByLabel(L.borneHaute).fill("1,00");

    // Act
    await modale.getByRole("button", { name: L.enregistrerBornes }).click();

    // Assert
    await expect(modale.getByText(X.ordre)).toBeVisible();
    await expect(modale.getByLabel(L.borneHaute)).toHaveAttribute("aria-invalid", "true");
    await controlerModale(page);
  });
});
