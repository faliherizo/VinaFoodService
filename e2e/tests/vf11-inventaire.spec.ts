import type { Page, Route } from "../src/session";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF11 } from "../src/donnees";

const PRISE_SIMULEE = "e2e-vf11-prise-en-cours";
const FARINE = "e2e-vf11-farine";

interface ReferenceBrute { readonly id: string; readonly libelles?: Readonly<Record<string, string>> | null }
interface ReferencesBrutes { readonly periodicites?: readonly ReferenceBrute[] | null; readonly unites?: readonly ReferenceBrute[] | null }

async function choisirSite(page: Page): Promise<void> {
  await page.getByLabel(VF11.libelles.choixSite, { exact: true }).selectOption({ label: VF11.site });
}

function json(route: Route, corps: unknown, status = 200): Promise<void> {
  return route.fulfill({ status, contentType: status < 400 ? "application/json" : "application/problem+json", body: JSON.stringify(corps) });
}

/**
 * Prise en cours servie par des routes simulées (aucune prise n'est commencée sur le serveur) : la périodicité et l'unité sont
 * celles des catalogues du tenant ; le compte enregistré revient hors seuil, et « Terminer » est refusé tant qu'il reste à confirmer.
 */
async function simulerPriseEnCours(page: Page, references: ReferencesBrutes): Promise<void> {
  const periodicite = references.periodicites?.find((candidate) => candidate.libelles?.["fr-CA"] === VF11.periodicite)
    ?? references.periodicites?.[0];
  const unite = references.unites?.[0]?.id ?? "kg";
  const prise = { id: PRISE_SIMULEE, siteId: "e2e-vf11-site", periodiciteId: periodicite?.id ?? "", etat: "EN_COURS",
    commenceeLe: "2026-12-04T12:40:00Z", commenceePar: null, termineeLe: null, comptees: 0, aCompter: 1, aConfirmer: 0,
    comptageAveugle: true, seuilEcart: 10 };
  const ligne = { denreeId: FARINE, code: "FAR", nom: VF11.denree, unitePrincipaleId: unite, unites: [unite], quantite: null, aConfirmer: false };
  await page.route(`**/api/v1/inventaire/prises/${PRISE_SIMULEE}**`, (route) => {
    const { pathname } = new URL(route.request().url());
    if (pathname.endsWith("/terminer")) {
      return json(route, { status: 409, code: "inventaire.prise.ecarts-a-confirmer" }, 409);
    }
    if (route.request().method() === "PUT") {
      return json(route, { ...ligne, quantite: 1, aConfirmer: true, theorique: 10, ecart: -9, ecartPourcentage: -90 });
    }
    return pathname.endsWith("/lignes") ? json(route, { elements: [ligne], page: 1, totalPages: 1 }) : json(route, prise);
  });
}

/**
 * VF-11 — inventaire du site (EF-31, EF-32, EF-33, EF-35) : chaque état des deux écrans et de leurs modales est contrôlé (axe-core,
 * débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est enregistré : les saisies envoyées sont
 * refusées par le serveur, et la prise en cours est simulée ; aucun montant exact n'est attendu, le jeu de démonstration évolue.
 */
test.describe("VF-11 — inventaire, prises d'inventaire, écarts et ajustements", () => {
  test("l'inventaire donne la valeur de chaque site de la portée (EF-31)", async ({ page }) => {
    // Act
    await page.goto(VF11.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF11.libelles.titre })).toBeVisible();
    await expect(page.getByRole("table", { name: VF11.libelles.valeurs })).toContainText(VF11.site);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le site choisi montre ses indicateurs et son théorique par denrée (EF-33)", async ({ page }) => {
    // Arrange
    await page.goto(VF11.chemin);

    // Act
    await choisirSite(page);

    // Assert
    await expect(page.getByRole("list", { name: VF11.libelles.indicateurs })).toBeVisible();
    await expect(page.getByRole("table", { name: VF11.libelles.positions })).toContainText(VF11.denree);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le journal des mouvements s'affiche en ajout seul (EF-31)", async ({ page }) => {
    // Arrange
    await page.goto(VF11.chemin);
    await choisirSite(page);

    // Act
    await page.getByRole("tab", { name: VF11.libelles.ongletMouvements }).click();

    // Assert
    await expect(page.getByRole("table", { name: VF11.libelles.mouvements })).toContainText(VF11.denree);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le bilan apparie entrées et utilisations, et dit quoi corriger d'une période inversée (EF-35)", async ({ page }) => {
    // Arrange
    await page.goto(VF11.chemin);
    await choisirSite(page);
    await page.getByRole("tab", { name: VF11.libelles.ongletBilan }).click();
    await expect(page.getByRole("table", { name: VF11.libelles.bilan })).toBeVisible();
    await verifierConformite(page);

    // Act
    await page.getByLabel(VF11.libelles.au, { exact: true }).fill(VF11.periodeInversee.au);
    await page.getByLabel(VF11.libelles.du, { exact: true }).fill(VF11.periodeInversee.du);

    // Assert
    await expect(page.getByRole("alert")).toContainText(VF11.textes.periodeInvalide);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("l'ajustement exige une quantité et un motif, refusés sur leurs champs sans rien écrire (EF-33)", async ({ page }) => {
    // Arrange
    await page.goto(VF11.chemin);
    await choisirSite(page);
    await page.getByRole("button", { name: VF11.libelles.ajuster }).click();
    const modale = page.getByRole("dialog", { name: VF11.libelles.titreAjustement });
    await expect(modale.getByLabel(VF11.libelles.motifChamp)).toContainText(VF11.motif);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");

    // Act
    await modale.getByRole("button", { name: VF11.libelles.enregistrerAjustement }).click();

    // Assert
    await expect(modale.getByText(VF11.textes.quantiteInvalide)).toBeVisible();
    await expect(modale.getByLabel(VF11.libelles.quantite, { exact: true })).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la modale des paramètres de l'inventaire est conforme", async ({ page }) => {
    // Arrange
    await page.goto(VF11.chemin);

    // Act
    await page.getByRole("button", { name: VF11.libelles.parametres }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF11.libelles.parametres })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("les prises du site : historique, et une prise ne commence pas sans périodicité (EF-32)", async ({ page }) => {
    // Arrange
    await page.goto(VF11.cheminPrises);
    await choisirSite(page);
    await expect(page.getByRole("table", { name: VF11.libelles.prises })).toContainText(VF11.textes.terminee);
    await verifierConformite(page);

    // Act
    await page.getByRole("button", { name: VF11.libelles.commencer }).click();

    // Assert
    await expect(page.getByText(VF11.textes.periodiciteInvalide)).toBeVisible();
    await expect(page.getByLabel(VF11.libelles.periodiciteChamp)).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une prise terminée se lit seulement (EF-32)", async ({ page }) => {
    // Arrange
    await page.goto(VF11.cheminPrises);
    await choisirSite(page);
    // Filtre sur une cellule de corps : l'en-tête « Terminée le » contient aussi le mot, et à 390 px l'en-tête de colonne
    // précède la valeur dans le nom de la cellule.
    const etatTermine = page.getByRole("cell", { name: new RegExp(`${VF11.textes.terminee}$`) });
    const terminee = page.getByRole("row").filter({ has: etatTermine }).first();

    // Act
    await terminee.getByRole("link").click();

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF11.libelles.titrePrise })).toBeVisible();
    await expect(page.getByRole("link", { name: VF11.libelles.retour })).toBeVisible();
    await expect(page.getByRole("button", { name: VF11.libelles.terminer })).toHaveCount(0);
    await expect(page.getByLabel(VF11.libelles.quantiteComptee)).toHaveCount(0);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la prise en cours sur tablette : compter, écart hors seuil annoncé, « Terminer » refusé (EF-32, EF-63)", async ({ page }) => {
    // Arrange
    const reponse = page.waitForResponse((candidate) => candidate.url().includes("/api/v1/inventaire/references"));
    await page.goto(VF11.cheminPrises);
    await simulerPriseEnCours(page, (await (await reponse).json()) as ReferencesBrutes);
    await page.goto(`${VF11.cheminPrises}/${PRISE_SIMULEE}`);
    const carte = page.getByRole("listitem", { name: VF11.denree });
    await expect(page.getByRole("list", { name: VF11.libelles.articles })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
    await carte.getByRole("button", { name: VF11.libelles.plus }).click();
    await carte.getByRole("button", { name: VF11.libelles.enregistrerCompte }).click();
    await expect(carte.getByRole("alert")).toContainText(VF11.textes.ecart);
    await expect(carte.getByRole("button", { name: VF11.libelles.confirmerCompte })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");

    // Act
    await page.getByRole("button", { name: VF11.libelles.terminer }).click();

    // Assert
    await expect(page.getByText(VF11.textes.ecartsAConfirmer)).toBeVisible();
    await expect(page.getByRole("link", { name: VF11.libelles.suspendre })).toBeVisible();
    await verifierConformite(page);
  });
});
