import { expect, test, type APIRequestContext, type Locator, type Page } from "../src/session";
import { verifierConformite } from "../src/conformite";
import { ADRESSE_API, jeton } from "../src/api";
import { ecranAjoutMt11, MT11 } from "../src/donnees";

/** Consigne de l'organisation sur l'écran de référence, posée par l'API (Arrange idempotent : la même à chaque tir et chaque largeur). */
async function poserConsigne(request: APIRequestContext): Promise<void> {
  const reponse = await request.post(`${ADRESSE_API}/api/v1/configuration/aides/${MT11.cleConsigne}`, {
    headers: { Authorization: `Bearer ${jeton(MT11.tenant)}` },
    data: { blocs: { "fr-CA": [{ type: "PARAGRAPHE", texte: MT11.consigneDemonstration }] } } });
  expect(reponse.ok()).toBe(true);
}

/**
 * MT-11 — aide en ligne : l'aide de l'écran s'ouvre en modale sans quitter l'écran, consignes de l'organisation comprises (règles 1 à 4) ;
 * la page « Aide » indexe les écrans permis (règle 7) ; l'organisation ajoute un complément, lien non sûr refusé sur son champ (CA-5).
 */
test.describe("MT-11 — aide en ligne", () => {
  test.beforeEach(async ({ request }) => {
    await poserConsigne(request);
  });

  test("l'aide de l'écran courant présente l'aide de l'éditeur et la consigne de l'organisation", async ({ page }) => {
    // Arrange
    await page.goto(MT11.cheminConsigne);

    // Act
    await page.getByRole("button", { name: `Aide sur l'écran ${MT11.ecranConsigne}` }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: `Aide — ${MT11.ecranConsigne}` });
    await expect(modale.getByText(MT11.consigneDemonstration)).toBeVisible();
    await expect(page).toHaveURL(new RegExp(`${MT11.cheminConsigne}$`));
    await verifierConformite(page);
  });

  test("la page « Aide » retrouve un écran par mot du titre", async ({ page }) => {
    // Arrange
    await page.goto("/aide");
    await page.getByRole("searchbox", { name: "Chercher un écran" }).fill(MT11.recherche);

    // Act
    await page.getByRole("button", { name: "Chercher", exact: true }).click();

    // Assert
    await expect(page.getByRole("button", { name: `Lire l'aide — ${MT11.ecranConsigne}` })).toBeVisible();
    await verifierConformite(page);
  });

  test("un lien non sûr est refusé sur son champ (CA-5), modale conforme", async ({ page }) => {
    // Arrange
    const modale = await ouvrirAjout(page, MT11.ajout.refus.cle);
    await modale.getByLabel("Adresse du lien 2").fill(MT11.ajout.lienInvalide);

    // Act
    await modale.getByRole("button", { name: "Enregistrer le complément" }).click();

    // Assert
    await expect(modale.getByText(MT11.attendus.lienInvalide)).toBeVisible();
    await verifierConformite(page);
  });

  test("l'organisation ajoute un complément à un écran", async ({ page, request }, testInfo) => {
    // Arrange
    const cible = ecranAjoutMt11(testInfo.project.name);
    await request.post(`${ADRESSE_API}/api/v1/configuration/aides/${cible.cle}/retrait`,
      { headers: { Authorization: `Bearer ${jeton(MT11.tenant)}` } });
    const modale = await ouvrirAjout(page, cible.cle);
    await modale.getByLabel("Adresse du lien 2").fill(MT11.ajout.lienValide);

    // Act
    await modale.getByRole("button", { name: "Enregistrer le complément" }).click();

    // Assert
    await expect(modale).toBeHidden();
    await expect(page.getByRole("rowheader", { name: cible.ecran, exact: true })).toBeVisible();
    await verifierConformite(page);
  });

  test("la modification d'un complément existant s'ouvre en modale conforme", async ({ page }) => {
    // Arrange
    await page.goto("/administration/aides");

    // Act
    await page.getByRole("button", { name: `Modifier le complément — ${MT11.ecranConsigne}` }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: `Modifier le complément — ${MT11.ecranConsigne}` })).toBeVisible();
    await verifierConformite(page);
  });

  test("le retrait d'un complément demande une confirmation conforme", async ({ page }) => {
    // Arrange
    await page.goto("/administration/aides");

    // Act
    await page.getByRole("button", { name: `Retirer le complément — ${MT11.ecranConsigne}` }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: `Retirer le complément — ${MT11.ecranConsigne}` })).toBeVisible();
    await verifierConformite(page);
  });
});

/** Modale « Ajouter un complément » remplie pour cet écran : paragraphe, puis lien dont l'adresse reste à saisir. */
async function ouvrirAjout(page: Page, cle: string): Promise<Locator> {
  await page.goto("/administration/aides");
  await page.getByRole("button", { name: "Ajouter un complément" }).click();
  const modale = page.getByRole("dialog", { name: "Ajouter un complément" });
  await modale.getByLabel("Écran").selectOption(cle);
  await modale.getByLabel("Texte du bloc 1").fill(MT11.ajout.texte);
  await modale.getByRole("group", { name: "Français (requis)" }).getByRole("button", { name: "Ajouter un lien" }).click();
  await modale.getByLabel("Libellé du lien 2").fill(MT11.ajout.libelleLien);
  return modale;
}
