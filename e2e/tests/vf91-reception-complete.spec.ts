import type { Page } from "../src/session";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF10, VF91 } from "../src/donnees";

type Brut = Record<string, unknown>;

/** Hauteur des commandes de la réception : la tablette est tenue au quai (maquette 13). */
async function verifierCiblesTablette(page: Page): Promise<void> {
  const hauteurs = await page.locator("main.page-reception").locator("button, a.bouton, input:not([type=checkbox]), select")
    .evaluateAll((elements) => elements.filter((element) => element.getClientRects().length > 0)
      .map((element) => Math.round(element.getBoundingClientRect().height)));
  expect(hauteurs.length).toBeGreaterThan(0);
  expect(hauteurs.filter((hauteur) => hauteur < Number(VF10.cibleTablette))).toEqual([]);
}

function constat(quantiteLivree: number, quantiteRetournee: number): Brut {
  return { quantiteLivree, quantiteRetournee, quantiteAcceptee: quantiteLivree - quantiteRetournee,
    motifRetourId: null, substitution: null, peremptionLe: null, numeroLot: null, lieuStockageId: null,
    ecart: quantiteLivree < 1 ? "MANQUANT" : "EXACT", saisie: VF91.acte };
}

/**
 * Réception de la commande de vf10 telle que le serveur la rend, présentée autrement : seule la lecture (GET) est simulée, toute
 * écriture passe au serveur. Les lieux et les substituts sont simulés.
 */
async function simuler(page: Page, presenter: (reception: Brut, articles: readonly Brut[]) => Brut): Promise<void> {
  await page.route(VF91.routeReception, async (route) => {
    if (route.request().method() !== "GET") {
      await route.fallback();
      return;
    }
    const reponse = await route.fetch();
    const reception = await reponse.json() as Brut;
    await route.fulfill({ response: reponse, json: presenter(reception, (reception["articles"] ?? []) as readonly Brut[]) });
  });
  await page.route(VF91.routeLieux, (route) => route.fulfill({ json: { lieux: [VF91.lieu] } }));
  await page.route(VF91.routeSubstituts, (route) => route.fulfill({ json: { substituts: [VF91.substitut] } }));
}

/** Deuxième livraison attestée, reliquat attendu : le premier article est livré à moitié, les autres en entier. */
async function reliquatAttendu(page: Page): Promise<void> {
  await simuler(page, (reception, articles) => ({ ...reception, etat: "ATTESTEE", rang: 2, reliquat: "ATTENDU", soldeReliquat: null,
    numeroBonLivraison: VF91.bonCourant.numero, livreeLe: VF91.bonCourant.livreeLe, commencee: VF91.acte, attestee: VF91.acte,
    livraisonsPrecedentes: [{ rang: 1, numeroBonLivraison: VF91.bonPrecedent.numero, livreeLe: VF91.bonPrecedent.livreeLe,
      attestee: VF91.acte }],
    articles: articles.map((article, rang) => ({ ...article, restante: rang === 0 ? 0.5 : 0,
      constat: constat(rang === 0 ? 0.5 : 1, 0) })) }));
  await page.goto(`${VF10.listeChemin}/${VF10.envoyeeId}`);
}

/** Réception en cours : le premier article est constaté non conforme (retourné en entier), les autres restent à constater. */
async function retourEnCours(page: Page): Promise<void> {
  await simuler(page, (reception, articles) => ({ ...reception, etat: "EN_COURS", numeroBonLivraison: VF91.bonCourant.numero,
    livreeLe: VF91.bonCourant.livreeLe, commencee: VF91.acte, attestee: null,
    articles: articles.map((article, rang) => ({ ...article, constat: rang === 0 ? { ...constat(1, 1), motifRetourId: null } : null })) }));
  await page.goto(`${VF10.listeChemin}/${VF10.envoyeeId}`);
}

/**
 * VF-91 — réception complète : livraison partielle et reliquat, solde, livraisons précédentes, photos de la non-conformité,
 * substitution par une autre denrée du fournisseur et lieu de stockage. Chaque état est contrôlé (axe-core, débordement, cibles,
 * superposition) à chaque largeur de référence. Rien n'est enregistré : la réception est relue puis présentée autrement, et seuls des
 * refus locaux sont provoqués.
 */
test.describe("VF-91 — réception complète", () => {
  test("une deuxième livraison attestée annonce le reliquat attendu et ses deux suites (EF-41, EF-42)", async ({ page }) => {
    // Act
    await reliquatAttendu(page);

    // Assert
    await expect(page.getByText(VF91.textes.livraison, { exact: true })).toBeVisible();
    await expect(page.getByText(VF91.textes.reliquatAttendu)).toBeVisible();
    await expect(page.locator(".pastille", { hasText: VF91.textes.pastilleReliquat })).toBeVisible();
    await expect(page.getByRole("button", { name: VF91.libelles.livraisonSuivante })).toBeVisible();
    await expect(page.getByRole("button", { name: VF91.libelles.solder })).toBeVisible();
    await verifierCiblesTablette(page);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le solde du reliquat exige un motif (EF-41)", async ({ page }) => {
    // Arrange
    await reliquatAttendu(page);
    await page.getByRole("button", { name: VF91.libelles.solder }).click();
    const modale = page.getByRole("dialog", { name: VF91.libelles.titreSolde });

    // Act
    await modale.getByRole("button", { name: VF91.libelles.solder }).click();

    // Assert
    await expect(modale.getByText(VF91.textes.motifInvalide)).toBeVisible();
    await expect(modale.getByLabel(VF91.libelles.motif)).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await modale.getByRole("button", { name: VF91.libelles.fermer }).click();
    await expect(page.getByRole("dialog")).toHaveCount(0);
  });

  test("la livraison suivante se reçoit avec un nouveau bon, les livraisons précédentes rappelées (EF-39, EF-41)", async ({ page }) => {
    // Arrange
    await reliquatAttendu(page);

    // Act
    await page.getByRole("button", { name: VF91.libelles.livraisonSuivante }).click();

    // Assert
    await expect(page.getByText(VF91.textes.suivante)).toBeVisible();
    await expect(page.getByRole("heading", { level: 3, name: VF91.libelles.livraisonsPrecedentes })).toBeVisible();
    await expect(page.getByText(VF91.textes.livraisonPrecedente)).toBeVisible();
    await expect(page.getByRole("button", { name: VF91.libelles.commencerSuivante })).toBeVisible();
    await verifierCiblesTablette(page);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("un article retourné reçoit une photo de la non-conformité, exigée avant l'envoi (EF-39)", async ({ page }) => {
    // Arrange
    await retourEnCours(page);
    const photos = page.getByRole("region", { name: new RegExp(`^${VF91.textes.photos}`) });

    // Act
    await photos.getByRole("button", { name: VF91.libelles.joindre }).click();

    // Assert
    await expect(photos.getByText(VF91.textes.photoRequise)).toBeVisible();
    await verifierCiblesTablette(page);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le constat propose une autre denrée du fournisseur, son écart de prix et le lieu de stockage (EF-39, EF-40)", async ({ page }) => {
    // Arrange
    await retourEnCours(page);
    await page.getByRole("button", { name: new RegExp(`^${VF91.textes.constater}`) }).first().click();
    const modale = page.getByRole("dialog");
    await modale.getByRole("checkbox", { name: VF91.libelles.estSubstitue }).check();
    await modale.getByRole("searchbox", { name: VF91.libelles.recherche }).fill(VF91.recherche);
    await expect(modale.getByText(VF91.textes.trouvee)).toBeVisible();

    // Act
    await modale.getByRole("button", { name: new RegExp(`^${VF91.textes.choisir.replace(/[()]/g, "\\$&")}`) }).click();

    // Assert
    await expect(modale.getByText(new RegExp(`^${VF91.textes.choisi.replace(/[()]/g, "\\$&")}`))).toBeVisible();
    await expect(modale.getByText(new RegExp(`^${VF91.textes.ecart}`))).toBeVisible();
    await expect(modale.getByLabel(VF91.libelles.lieu)).toContainText(VF91.lieu.nom);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });
});
