import type { Page } from "../src/session";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF15 } from "../src/donnees";

/** Données du site téléchargées, augmentées d'une réception attendue fictive (le jeu de démonstration n'en a aucune en cours). */
async function receptionAttendue(page: Page): Promise<void> {
  await page.route(VF15.routePaquet, async (route) => {
    const reponse = await route.fetch();
    const paquet = await reponse.json() as Record<string, unknown>;
    await route.fulfill({ response: reponse, json: { ...paquet, receptions: [VF15.reception] } });
  });
}

/** Serveur de synchronisation simulé : chaque saisie rejouée est en conflit (rien n'est écrit). */
async function rejeuEnConflit(page: Page): Promise<void> {
  await page.route(VF15.routeLots, async (route) => {
    const corps = route.request().postDataJSON() as { readonly operations: readonly { readonly operationId: string }[] };
    await route.fulfill({ json: { resultats: corps.operations.map((operation) => ({ operationId: operation.operationId,
      statut: "CONFLIT", code: "commun.conflit.modification-concurrente", version: null, conflit: VF15.conflit })) } });
  });
}

async function telecharger(page: Page): Promise<void> {
  await page.goto(VF15.chemin);
  await page.getByLabel(VF15.libelles.choixSite).selectOption({ label: VF15.site });
  await page.getByRole("button", { name: VF15.libelles.telecharger }).click();
  await expect(page.getByText(VF15.textes.validite)).toBeVisible();
}

async function saisirHorsLigne(page: Page): Promise<void> {
  await page.context().setOffline(true);
  await expect(page.getByRole("region", { name: VF15.libelles.region })).toContainText(VF15.textes.horsLigne);
  await page.getByLabel(VF15.libelles.quantiteLivree).fill(VF15.quantiteLivree);
  await page.getByRole("button", { name: VF15.libelles.enregistrerConstat }).click();
}

/**
 * VF-15 — tablette hors ligne (EF-38, EF-58, ENF-15 ; maquette 16) : chaque état de l'écran est contrôlé (axe-core, débordement,
 * cibles ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est enregistré : la réception attendue et le conflit viennent
 * de routes simulées, et le conflit est résolu en gardant la donnée du serveur.
 */
test.describe("VF-15 — tablette hors ligne : téléchargement, saisie, synchronisation, conflits", () => {
  test("la tablette sans données invite à télécharger celles du site (EF-38)", async ({ page }) => {
    // Act
    await page.goto(VF15.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF15.libelles.titre })).toBeVisible();
    await expect(page.getByText(VF15.textes.aucuneDonnee)).toBeVisible();
    await expect(page.getByRole("region", { name: VF15.libelles.region })).toContainText(VF15.textes.enLigne);
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });

  test("les données du site téléchargées portent leur validité fixée par le tenant (EF-38, ENF-15)", async ({ page }) => {
    // Arrange
    await receptionAttendue(page);

    // Act
    await telecharger(page);

    // Assert
    await expect(page.getByRole("button", { name: VF15.libelles.telechargerDeNouveau })).toBeEnabled();
    await expect(page.getByRole("button", { name: VF15.libelles.enregistrerConstat })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });

  test("hors ligne, le constat reste en attente sur la tablette (EF-38, EF-58)", async ({ page }) => {
    // Arrange
    await receptionAttendue(page);
    await telecharger(page);

    // Act
    await saisirHorsLigne(page);

    // Assert
    await expect(page.getByRole("region", { name: VF15.libelles.region })).toContainText(VF15.textes.enAttente);
    await expect(page.getByRole("cell", { name: VF15.textes.attente })).toBeVisible();
    await expect(page.getByText(VF15.textes.requiertReseau)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page);
    await page.context().setOffline(false);
  });

  test("au retour du réseau, un conflit est présenté et résolu sans écrasement (ENF-15)", async ({ page }) => {
    // Arrange
    await receptionAttendue(page);
    await rejeuEnConflit(page);
    await telecharger(page);
    await saisirHorsLigne(page);
    await page.context().setOffline(false);
    const carte = page.getByRole("article", { name: VF15.libelles.carteConflit });
    await expect(carte).toBeFocused();
    await expect(page.getByRole("region", { name: VF15.libelles.region })).toContainText(VF15.textes.conflit);
    await verifierConformite(page);
    await verifierSansSuperposition(page);

    // Act
    await carte.getByRole("button", { name: VF15.libelles.garderServeur }).click();

    // Assert
    await expect(page.getByText(VF15.textes.aucuneSaisie)).toBeVisible();
    await verifierConformite(page);
  });
});
