import type { Locator, Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { titreVf03, VF28 } from "../src/donnees";

const L = VF28.libelles;
const T = VF28.titres;
const X = VF28.textes;

/** Contrôle la page entière : axe-core, débordement horizontal, cibles et superposition. */
async function controlerPage(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

/** Contrôle la modale ouverte, puis la referme sans rien enregistrer. */
async function controlerPuisFermer(page: Page, modale: Locator): Promise<void> {
  await expect(modale).toBeVisible();
  await verifierConformite(page);
  await verifierSansSuperposition(page, "dialog[open]");
  await modale.getByRole("button", { name: L.fermer, exact: true }).click();
  await expect(modale).toBeHidden();
}

/** Rangée du connecteur de démonstration au tableau de bord des connecteurs. */
async function connecteur(page: Page): Promise<Locator> {
  const rangee = page.getByRole("region", { name: T.connecteurs }).getByRole("row").filter({ hasText: VF28.fournisseur });
  await expect(rangee).toBeVisible();
  return rangee;
}

/**
 * VF-28 — échanges fournisseurs (EF-09, EF-37, EF-41) : l'onglet « Connecteurs », la modale de réglage, celle des hôtes autorisés,
 * le journal d'un fournisseur et les écarts d'un avis de livraison sont contrôlés à chaque largeur de référence. Seul un essai de
 * connexion est provoqué ; libellés et données fictives viennent de `donnees/vf28-echanges-fournisseurs.json`.
 */
test.describe("VF-28 — échanges fournisseurs", () => {
  test("l'onglet Connecteurs montre hôtes autorisés, connecteur, envois et avis (EF-09, EF-37, EF-41)", async ({ page }) => {
    // Act
    await page.goto(VF28.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: T.page })).toBeVisible();
    await expect(page.getByRole("tab", { name: L.ongletConnecteurs, selected: true })).toBeVisible();
    await expect(page.getByText(VF28.hote, { exact: true })).toBeVisible();
    await expect(await connecteur(page)).toBeVisible();
    // L'avis se cherche dans sa région : le journal des échanges porte la même référence, et à 390 px l'en-tête de colonne
    // (`data-libelle`, un mot) précède la valeur dans le nom de la cellule ; la cellule d'actions, elle, se termine aussi
    // par la référence.
    await expect(page.getByRole("region", { name: L.regionAvis }).getByRole("cell", { name: new RegExp(`^(\\S+ )?${VF28.avis}$`) })).toBeVisible();
    await controlerPage(page);
  });

  test("tester le connecteur annonce le résultat (EF-09)", async ({ page }) => {
    // Arrange
    await page.goto(VF28.chemin);
    const rangee = await connecteur(page);

    // Act
    await rangee.getByRole("button", { name: titreVf03(T.tester, VF28.fournisseur) }).click();

    // Assert
    await expect(page.getByRole("region", { name: T.connecteurs }).getByRole("status"))
      .toContainText(titreVf03(X.connexionReussie, VF28.fournisseur));
    await controlerPage(page);
  });

  test("la modale de réglage ne demande que le nom du secret et se referme sans rien enregistrer (EF-09)", async ({ page }) => {
    // Arrange
    await page.goto(VF28.chemin);
    const rangee = await connecteur(page);

    // Act
    await rangee.getByRole("button", { name: titreVf03(T.regler, VF28.fournisseur) }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: titreVf03(T.regler, VF28.fournisseur) });
    await expect(modale).toContainText(X.secretAuCoffre);
    await controlerPuisFermer(page, modale);
  });

  test("la modale des hôtes autorisés est conforme et se referme sans rien enregistrer (EF-09)", async ({ page }) => {
    // Arrange
    await page.goto(VF28.chemin);

    // Act
    await page.getByRole("button", { name: L.modifierHotes }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: L.modifierHotes });
    await expect(modale).toBeVisible();
    await controlerPuisFermer(page, modale);
  });

  test("le journal d'un fournisseur se lit sans contenu échangé (EF-09)", async ({ page }) => {
    // Arrange
    await page.goto(VF28.chemin);
    const rangee = await connecteur(page);

    // Act
    await rangee.getByRole("button", { name: titreVf03(T.journal, VF28.fournisseur) }).click();

    // Assert
    await expect(page.getByRole("heading", { name: titreVf03(T.journalDe, VF28.fournisseur) })).toBeVisible();
    await controlerPage(page);
  });

  test("l'avis de livraison est comparé à sa commande, chaque écart expliqué (EF-41)", async ({ page }) => {
    // Arrange
    await page.goto(VF28.chemin);

    // Act
    await page.getByRole("button", { name: titreVf03(T.ecarts, VF28.avis) }).click();

    // Assert
    const detail = page.getByRole("region", { name: titreVf03(T.detail, VF28.avis) });
    await expect(detail).toContainText(VF28.commande);
    await expect(detail).toContainText(X.quantite);
    await expect(detail).toContainText(X.nonCommande);
    await controlerPage(page);
    await detail.getByRole("button", { name: L.fermerEcarts }).click();
    await expect(detail).toBeHidden();
  });
});
