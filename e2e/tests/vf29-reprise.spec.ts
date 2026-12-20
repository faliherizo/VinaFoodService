import type { Locator, Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { titreVf03, VF29 } from "../src/donnees";

const L = VF29.libelles;
const T = VF29.titres;
const X = VF29.textes;

/**
 * Nom accessible qui se termine par la valeur : à 390 px, l'en-tête de colonne écrit par `::before` (attribut `data-libelle`)
 * précède la valeur dans le nom de la cellule, ce qui exclut une recherche exacte.
 */
function finDeNom(valeur: string): RegExp {
  return new RegExp(`(^|\\s)${valeur.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}$`);
}

/** Contrôle la page entière : axe-core, débordement horizontal, cibles et superposition. */
async function controlerPage(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

/** Contrôle la modale ouverte, puis la referme sans rien appliquer. */
async function controlerPuisFermer(page: Page, modale: Locator): Promise<void> {
  await expect(modale).toBeVisible();
  await verifierConformite(page);
  await verifierSansSuperposition(page, "dialog[open]");
  await modale.getByRole("button", { name: L.fermer, exact: true }).click();
  await expect(modale).toBeHidden();
}

/** Dépose un fichier de denrées et attend le verdict annoncé. */
async function deposer(page: Page, fichier: { readonly nom: string; readonly contenu: string }): Promise<Locator> {
  await page.getByLabel(L.type).selectOption({ label: L.typeDenrees });
  await page.getByLabel(L.fichier).setInputFiles({ name: fichier.nom, mimeType: "text/csv", buffer: Buffer.from(fichier.contenu, "utf8") });
  await page.getByRole("button", { name: L.valider }).click();
  const verdict = page.getByRole("region", { name: L.nouveauLot }).getByRole("status");
  await expect(verdict).toContainText(X.verdict);
  return verdict;
}

/**
 * Ligne du lot de démonstration : les lots déposés par les tirs précédents le repoussent vers les pages suivantes, parcourues
 * jusqu'à le trouver.
 */
async function lotDeDemonstration(page: Page): Promise<Locator> {
  const ligne = page.getByRole("row").filter({ hasText: VF29.lotDemonstration.numero });
  await expect(page.getByRole("table")).toBeVisible();
  const pagination = page.getByRole("navigation", { name: L.pagination });
  const suivante = pagination.getByRole("button", { name: L.pageSuivante });
  const position = pagination.locator("[aria-live]");
  while (await ligne.count() === 0 && await suivante.isEnabled()) {
    const avant = await position.textContent() ?? "";
    await suivante.click();
    await expect(position).not.toHaveText(avant);
    await expect(page.getByRole("table")).toBeVisible();
  }
  await expect(ligne).toBeVisible();
  return ligne;
}

/**
 * VF-29 — reprise des données (EF-59) : l'écran, le rapport d'un lot, le dépôt d'un fichier valide et d'un fichier en erreur et la
 * modale d'application sont contrôlés à chaque largeur de référence. Rien n'est appliqué ; libellés et fichiers fictifs viennent de
 * `donnees/vf29-reprise.json`.
 */
test.describe("VF-29 — reprise des données", () => {
  test("l'écran liste les gabarits et le lot de démonstration validé avec erreurs (EF-59)", async ({ page }) => {
    // Act
    await page.goto(VF29.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: T.page })).toBeVisible();
    await expect(page.getByRole("button", { name: L.telechargerGabarit })).toBeVisible();
    await expect(await lotDeDemonstration(page)).toContainText(X.valideAvecErreurs);
    await controlerPage(page);
  });

  test("le rapport du lot dit, par colonne, quoi corriger, et filtre les lignes rejetées (EF-59)", async ({ page }) => {
    // Arrange
    await page.goto(VF29.chemin);
    await (await lotDeDemonstration(page)).getByRole("button", { name: titreVf03(T.rapport, VF29.lotDemonstration.numero) }).click();
    await expect(page.getByText(X.uniteInconnue)).toBeVisible();

    // Act
    await page.getByLabel(L.seulementRejetees).check();

    // Assert
    await expect(page.getByRole("cell", { name: finDeNom(VF29.lotDemonstration.cleRejetee) })).toBeVisible();
    await expect(page.getByRole("cell", { name: finDeNom(VF29.lotDemonstration.cleAAppliquer) })).toBeHidden();
    await controlerPage(page);
  });

  test("un fichier valide est validé sans rien écrire (EF-59)", async ({ page }) => {
    // Arrange
    await page.goto(VF29.chemin);

    // Act
    const verdict = await deposer(page, VF29.fichierValide);

    // Assert
    await expect(verdict).toContainText(X.valide);
    await controlerPage(page);
  });

  test("un fichier dont chaque ligne est en erreur est rejeté, rapport par colonne (EF-59)", async ({ page }) => {
    // Arrange
    await page.goto(VF29.chemin);
    const verdict = await deposer(page, VF29.fichierEnErreur);
    await expect(verdict).toContainText(X.rejete);

    // Act
    await verdict.getByRole("button").click();

    // Assert
    await expect(page.getByText(X.categorieInconnue)).toBeVisible();
    await expect(page.getByRole("button", { name: L.telechargerRapport })).toBeVisible();
    await controlerPage(page);
  });

  test("la modale d'application est conforme et se referme sans appliquer (EF-59)", async ({ page }) => {
    // Arrange
    await page.goto(VF29.chemin);
    const ligne = await lotDeDemonstration(page);

    // Act
    await ligne.getByRole("button", { name: titreVf03(T.appliquer, VF29.lotDemonstration.numero) }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: titreVf03(T.appliquer, VF29.lotDemonstration.numero) });
    await expect(modale).toContainText(X.transaction);
    await controlerPuisFermer(page, modale);
  });
});
