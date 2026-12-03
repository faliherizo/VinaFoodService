import { expect, test, type Browser, type Page, type TestInfo } from "../src/session";
import { jetonOperateur, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { MT01BIS } from "../src/donnees";

/** Le jeton d'un opérateur de la plateforme est substitué au démarrage de l'onglet (session de développement, MT-01 bis règle 6). */
async function substituerJeton(page: Page, sujet: string): Promise<Page> {
  await page.addInitScript((jeton) => { sessionStorage.setItem("vinafood.jeton-developpement", jeton); }, jetonOperateur(sujet, MT01BIS.permissions));
  return page;
}

/** Second opérateur : un autre contexte, mêmes adresse et largeur que le projet en cours. */
async function autreOperateur(navigateur: Browser, info: TestInfo, sujet: string): Promise<Page> {
  const { baseURL, viewport } = info.project.use;
  const contexte = await navigateur.newContext({ ...(baseURL === undefined ? {} : { baseURL }), ...(viewport === undefined ? {} : { viewport }) });
  return substituerJeton(await contexte.newPage(), sujet);
}

/** MT-01 bis — console de la plateforme : menu restreint (CA-1), inscription (CA-2), suspension (CA-3), destruction à deux (CA-4). */
test.describe("MT-01 bis — console de la plateforme", () => {
  test("un tenant inscrit, suspendu puis détruit après approbation par une autre personne est attesté", async ({ browser, page }, info) => {
    // Parcours long (deux opérateurs, quatre modales, contrôles axe-core) : délai triplé.
    test.slow();

    // Arrange
    const code = valeurUnique(MT01BIS.gabaritCode);
    const demandeur = await substituerJeton(page, MT01BIS.demandeur);
    await demandeur.goto("/");
    await expect(demandeur.getByRole("heading", { level: 1, name: MT01BIS.attendus.titre })).toBeVisible();
    await demandeur.getByRole("button", { name: "Inscrire un tenant" }).click();
    const inscription = demandeur.getByRole("dialog");
    await inscription.getByLabel("Code").fill(code);
    await inscription.getByLabel("Nom").fill(MT01BIS.nom);
    await inscription.getByLabel("Administrateur initial").fill(MT01BIS.administrateurInitial);
    await verifierConformite(demandeur);
    await inscription.getByRole("button", { name: "Inscrire le tenant" }).click();
    await demandeur.getByRole("link", { name: code }).click();
    await demandeur.getByRole("button", { name: "Suspendre le tenant" }).click();
    await demandeur.getByRole("dialog").getByLabel("Motif").fill(MT01BIS.motifSuspension);
    await demandeur.getByRole("dialog").getByRole("button", { name: "Suspendre" }).click();
    await expect(demandeur.getByText(MT01BIS.attendus.suspendu, { exact: true })).toBeVisible();
    await demandeur.getByRole("button", { name: "Demander la destruction" }).click();
    await demandeur.getByRole("dialog").getByLabel("Motif").fill(MT01BIS.motifDestruction);
    await demandeur.getByRole("dialog").getByLabel("Code du tenant (confirmation)").fill(code);
    await verifierConformite(demandeur);
    await demandeur.getByRole("dialog").getByRole("button", { name: "Demander la destruction" }).click();
    await demandeur.getByRole("button", { name: "Approuver la destruction" }).click();
    await demandeur.getByRole("dialog").getByRole("button", { name: "Détruire définitivement" }).click();
    await expect(demandeur.getByRole("dialog").getByText(MT01BIS.attendus.memePersonne)).toBeVisible();
    const fiche = demandeur.url();
    const approbateur = await autreOperateur(browser, info, MT01BIS.approbateur);
    await approbateur.goto(fiche);
    await approbateur.getByRole("button", { name: "Approuver la destruction" }).click();

    // Act
    await approbateur.getByRole("dialog").getByRole("button", { name: "Détruire définitivement" }).click();

    // Assert
    await expect(approbateur.getByRole("status").filter({ hasText: "Destruction exécutée" })).toBeVisible();
    await expect(approbateur.getByRole("table", { name: "Lignes détruites par table" })).toBeVisible();
    await expect(approbateur.getByRole("button", { name: "Réactiver le tenant" })).toHaveCount(0);
    await verifierConformite(approbateur);
  });
});
