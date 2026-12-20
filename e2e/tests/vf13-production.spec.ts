import { expect, test, type APIRequestContext } from "../src/session";
import { joursAvant } from "../src/aides";
import { ADRESSE_API, jeton } from "../src/api";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF13 } from "../src/donnees";

const { demonstration: DEMO } = VF13;
const PRODUCTION = `${ADRESSE_API}/api/v1/production`;

/** Lecture GET de l'API de production, au nom de l'administratrice de démonstration. */
async function lire<T>(request: APIRequestContext, chemin: string): Promise<T> {
  const reponse = await request.get(`${PRODUCTION}${chemin}`, { headers: { Authorization: `Bearer ${jeton(DEMO.tenant)}` } });
  expect(reponse.status(), await reponse.text()).toBe(200);
  return (await reponse.json()) as T;
}

/** Écriture de l'API de production (Arrange) ; le statut attendu est vérifié. */
async function ecrire(request: APIRequestContext, ecriture: { methode: "put" | "post"; chemin: string; corps: object; statut: number }):
Promise<void> {
  const reponse = await request[ecriture.methode](`${PRODUCTION}${ecriture.chemin}`, {
    headers: { Authorization: `Bearer ${jeton(DEMO.tenant)}` }, data: ecriture.corps });
  expect(reponse.status(), await reponse.text()).toBe(ecriture.statut);
}

/**
 * Journée du camp aujourd'hui (fuseau de la plateforme) : production du dîner, surplus de ce dîner et perte du jour, posés par l'API
 * s'ils manquent. Le jeu de démonstration les date du jour de la migration ; sur une base plus ancienne, ou déjà exercée, la spec ne
 * dépend ainsi ni de la date de création de la base ni de l'ordre des specs (VF-57). Rend le jour.
 */
async function journeeDuCamp(request: APIRequestContext): Promise<string> {
  const jour = joursAvant(0);
  const site = { siteId: DEMO.siteId, jour, typeRepasId: DEMO.typeRepasId };
  const journee = await lire<{ productions: { typeRepasId: string }[] }>(request, `/journee?siteId=${DEMO.siteId}&jour=${jour}`);
  if (!journee.productions.some((production) => production.typeRepasId === DEMO.typeRepasId)) {
    await ecrire(request, { methode: "put", chemin: "/productions", corps: { ...site, lignes: DEMO.production }, statut: 204 });
  }
  const surplus = await lire<{ elements: { recetteId: string }[] }>(request, `/surplus?siteId=${DEMO.siteId}&jour=${jour}&taille=100`);
  if (!surplus.elements.some((element) => element.recetteId === DEMO.surplus.recetteId)) {
    await ecrire(request, { methode: "post", chemin: "/surplus", corps: { ...site, ...DEMO.surplus, lieuId: DEMO.lieuId }, statut: 201 });
  }
  const pertes = await lire<{ elements: unknown[] }>(request, `/pertes?siteId=${DEMO.siteId}&du=${jour}&au=${jour}`);
  if (pertes.elements.length === 0) {
    await ecrire(request, { methode: "post", chemin: "/pertes", corps: { ...site, ...DEMO.perte }, statut: 201 });
  }
  return jour;
}

/**
 * VF-13 — journée du site et registres (EF-45, EF-46, EF-50, EF-63) : chaque écran et chaque modale du camp de démonstration
 * est contrôlé (axe-core, débordement, cibles, superposition) à chaque largeur de référence. Rien n'est enregistré : le
 * dépassement EF-63 est refusé par le serveur tant qu'il n'est pas confirmé, et l'essai revient corriger la quantité.
 */
test.describe("VF-13 — journée du site et registres", () => {
  test("la journée présente la production du repas et les surplus à utiliser en priorité (EF-45, EF-46)", async ({ page, request }) => {
    // Arrange
    const jour = await journeeDuCamp(request);

    // Act
    await page.goto(`${VF13.cheminJournee}&jour=${jour}&repas=${DEMO.typeRepasId}`);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF13.titreJournee })).toBeVisible();
    await expect(page.getByRole("table", { name: new RegExp(VF13.legendeProduction) })).toBeVisible();
    // D'autres specs inscrivent aussi des surplus de ce mets : au moins un est listé.
    await expect(page.getByRole("region", { name: VF13.aUtiliser }).getByText(new RegExp(VF13.surplusDemo)).first()).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("l'ajout d'un mets du bottin est conforme (EF-45)", async ({ page }) => {
    // Arrange
    await page.goto(VF13.cheminJournee);

    // Act
    await page.getByRole("button", { name: VF13.ajouterMets, exact: true }).click();

    // Assert
    await expect(page.getByRole("dialog")).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("les paramètres de production sont conformes", async ({ page }) => {
    // Arrange
    await page.goto(VF13.cheminJournee);

    // Act
    await page.getByRole("button", { name: VF13.parametres, exact: true }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF13.titreParametres })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("le registre des surplus liste le surplus du jour, à côté du registre de congélation (EF-46, EF-44)", async ({ page, request }) => {
    // Arrange
    const jour = await journeeDuCamp(request);

    // Act
    await page.goto(`${VF13.cheminSurplus}&jour=${jour}`);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF13.titreRegistres })).toBeVisible();
    await expect(page.getByRole("tab", { name: VF13.ongletCongelation })).not.toHaveAttribute("aria-disabled", "true");
    await expect(page.getByRole("table", { name: VF13.surplusDisponibles }).getByText(VF13.surplusDemo).first()).toBeVisible();
    await expect(page.getByRole("form", { name: VF13.formulaireSurplus })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le registre des pertes liste les pertes du jour et sa correction est conforme (EF-50)", async ({ page, request }) => {
    // Arrange
    const jour = await journeeDuCamp(request);
    await page.goto(`${VF13.cheminPertes}&jour=${jour}`);
    await expect(page.getByRole("table", { name: VF13.pertesDuJour })).toBeVisible();

    // Act
    await page.getByRole("button", { name: new RegExp(`^${VF13.corriger}`) }).first().click();

    // Assert
    await expect(page.getByRole("dialog", { name: new RegExp(VF13.titreCorrection) })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("une perte qui dépasse la production demande confirmation, sans rien enregistrer (EF-63)", async ({ page }) => {
    // Arrange
    await page.goto(VF13.cheminPertes);
    const saisie = page.getByRole("form", { name: VF13.formulairePerte });
    await expect(saisie.getByLabel(VF13.metsPerte).locator("option").nth(1)).toBeAttached();
    await saisie.getByLabel(VF13.metsPerte).selectOption({ index: 1 });
    await saisie.getByLabel(VF13.quantitePerte).fill(VF13.quantiteExcessive);
    await saisie.getByLabel(VF13.categorie).selectOption({ index: 1 });
    await saisie.getByLabel(VF13.cause).selectOption({ index: 1 });
    await saisie.getByRole("button", { name: VF13.enregistrerPerte }).click();
    await expect(saisie.getByRole("button", { name: VF13.confirmerDepassement })).toBeVisible();
    await verifierConformite(page);

    // Act
    await saisie.getByRole("button", { name: VF13.revenir }).click();

    // Assert
    await expect(saisie.getByRole("button", { name: VF13.confirmerDepassement })).toHaveCount(0);
    await verifierSansSuperposition(page, "main");
  });
});
