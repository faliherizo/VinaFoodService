import { expect, test, type Page } from "../src/session";
import { verifierConformite } from "../src/conformite";
import { ST14 } from "../src/donnees";
import { estJoint, motifSansService } from "../src/services";

/** Onglet sans session au premier chargement seulement : le retour du fournisseur peut ensuite ouvrir la session. */
async function sansSession(page: Page): Promise<void> {
  await page.addInitScript(() => {
    if (sessionStorage.getItem("e2e.st14.vide") === null) {
      sessionStorage.setItem("e2e.st14.vide", "1");
      sessionStorage.setItem("vinafood.jeton-developpement", "");
    }
  });
}

/** Passe par la page de connexion du fournisseur d'identité (Keycloak) avec cet identifiant et ce mot de passe de l'annuaire. */
async function seConnecter(page: Page, compte: { readonly identifiant: string; readonly motDePasse: string }): Promise<void> {
  await page.goto("/connexion");
  await page.getByRole("button", { name: ST14.attendus.bouton }).click();
  await page.locator(ST14.fournisseur.champIdentifiant).fill(compte.identifiant);
  await page.locator(ST14.fournisseur.champMotDePasse).fill(compte.motDePasse);
  await page.locator(ST14.fournisseur.boutonConnexion).click();
}

test.describe("ST-14 — connexion par le compte de l'organisation (annuaire LDAP fédéré)", () => {
  test.skip(!estJoint("oidc"), motifSansService("oidc"));

  test("une utilisatrice de l'annuaire ouvre sa session et atteint le tableau de bord de son tenant (CA-1, CA-3)", async ({ page }) => {
    // Arrange
    await sansSession(page);
    await page.goto("/connexion");
    await expect(page.getByRole("button", { name: ST14.attendus.bouton })).toBeVisible();
    await verifierConformite(page);

    // Act
    await seConnecter(page, ST14.utilisatrice);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: ST14.attendus.accueil })).toBeVisible();
    await verifierConformite(page);
  });

  test("un mauvais mot de passe n'ouvre aucune session (CA-2)", async ({ page }) => {
    // Arrange
    await sansSession(page);

    // Act
    await seConnecter(page, ST14.refus);

    // Assert
    await expect(page.locator(ST14.fournisseur.erreur)).toBeVisible();
    await expect(page).toHaveURL(/\/oidc\//);
  });
});
