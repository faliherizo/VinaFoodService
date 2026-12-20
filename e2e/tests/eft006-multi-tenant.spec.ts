import { expect, test, type APIRequestContext, type Browser, type Page, type TestInfo } from "../src/session";
import { creerRecette, nomUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { EFT006 } from "../src/donnees";

const BOTTIN = "/planification/recettes";

/** Onglet sans session, mêmes adresse et largeur que le projet en cours : la connexion se fait par la page /connexion. */
async function visiteur(navigateur: Browser, info: TestInfo): Promise<Page> {
  const { baseURL, viewport } = info.project.use;
  const contexte = await navigateur.newContext({ ...(baseURL === undefined ? {} : { baseURL }), ...(viewport === undefined ? {} : { viewport }) });
  return contexte.newPage();
}

/** Connexion par un profil de démonstration, puis recherche de la recette par son nom de mets (bottin de recettes). */
async function connecterEtChercher(page: Page, profil: string, nom: string): Promise<void> {
  await page.goto(BOTTIN);
  await page.getByRole("button", { name: profil }).click();
  await expect(page.getByRole("heading", { level: 1, name: EFT006.attendus.titreBottin })).toBeVisible();
  await page.getByLabel(EFT006.attendus.recherche).fill(nom);
}

/** Recette créée par l'API dans l'organisation de démonstration (Arrange) ; rend son nom de mets, unique à chaque tir. */
async function recetteDeDemonstration(request: APIRequestContext): Promise<string> {
  const nom = nomUnique(EFT006.recette.gabaritNom);
  await creerRecette(request, EFT006.tenant, nom, EFT006.recette.portionsBase);
  return nom;
}

/**
 * EFT-006 / EFT-001 — un même utilisateur (sujet « developpeur-local ») affecté à deux organisations : la recette créée dans
 * l'organisation de démonstration y est trouvée, et reste introuvable depuis l'organisation voisine.
 */
test.describe("EFT-006 — un utilisateur, deux tenants", () => {
  test("la recette de l'organisation de démonstration est introuvable depuis l'organisation voisine", async ({ browser, request }, info) => {
    // Arrange
    const nom = await recetteDeDemonstration(request);
    const page = await visiteur(browser, info);
    await connecterEtChercher(page, EFT006.profils.voisine, nom);

    // Act
    await page.getByRole("button", { name: "Rechercher", exact: true }).click();

    // Assert
    await expect(page.getByText(EFT006.attendus.aucune)).toBeVisible();
    await verifierConformite(page);
    await page.context().close();
  });

  test("le même utilisateur retrouve la recette dans l'organisation de démonstration", async ({ browser, request }, info) => {
    // Arrange
    const nom = await recetteDeDemonstration(request);
    const page = await visiteur(browser, info);
    await connecterEtChercher(page, EFT006.profils.demonstration, nom);

    // Act
    await page.getByRole("button", { name: "Rechercher", exact: true }).click();

    // Assert
    await expect(page.getByRole("link", { name: nom })).toBeVisible();
    await page.context().close();
  });
});
