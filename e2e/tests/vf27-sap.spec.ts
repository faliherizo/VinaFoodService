import type { Locator, Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { titreVf03, VF27 } from "../src/donnees";

const L = VF27.libelles;
const T = VF27.titres;
const X = VF27.textes;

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

/**
 * Cellule dont le nom finit par la valeur : à 390 px, l'en-tête de colonne écrit devant chaque valeur (data-libelle) entre dans le
 * nom de la cellule.
 */
function fin(valeur: string): RegExp {
  return new RegExp(`(^|\\s)${valeur.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}$`);
}

/** Échappe un libellé pour l'employer en tête d'une expression régulière. */
function debut(libelle: string): RegExp {
  return new RegExp(`^${libelle.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}`);
}

/**
 * VF-27 — connecteur financier (EF-56, ENF-04) : l'onglet « Connecteur financier », ses modales de réglage et de correspondance, la
 * quarantaine d'un chargement et la fraîcheur des données comptables de l'écran des budgets sont contrôlés à chaque largeur de
 * référence. Seul un essai de connexion est provoqué ; libellés et données fictives viennent de `donnees/vf27-sap.json`.
 */
test.describe("VF-27 — connecteur financier", () => {
  test("l'onglet montre le connecteur, ses correspondances, la boîte d'envoi et les chargements (EF-56)", async ({ page }) => {
    // Act
    await page.goto(VF27.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: T.page })).toBeVisible();
    await expect(page.getByRole("tab", { name: L.ongletFinancier, selected: true })).toBeVisible();
    await expect(page.getByRole("region", { name: T.connecteur })).toContainText(X.strategie);
    await expect(page.getByRole("region", { name: T.correspondances }).getByRole("cell", { name: fin(VF27.centreCouts) }).first()).toBeVisible();
    await expect(page.getByRole("region", { name: T.envois }).getByRole("cell", { name: fin(VF27.commande) })).toBeVisible();
    await expect(page.getByRole("region", { name: T.chargements }).getByRole("row")).not.toHaveCount(0);
    await controlerPage(page);
  });

  test("tester la connexion annonce le résultat (EF-56)", async ({ page }) => {
    // Arrange
    await page.goto(VF27.chemin);
    const connecteur = page.getByRole("region", { name: T.connecteur });
    await expect(connecteur).toContainText(X.strategie);

    // Act
    await connecteur.getByRole("button", { name: L.tester }).click();

    // Assert
    await expect(connecteur.getByRole("status")).toContainText(X.connexionReussie);
    await controlerPage(page);
  });

  test("la modale de réglage ne demande que le nom du secret et se referme sans rien enregistrer (ENF-04)", async ({ page }) => {
    // Arrange
    await page.goto(VF27.chemin);

    // Act
    await page.getByRole("button", { name: L.regler }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: L.regler });
    await expect(modale).toContainText(X.secretAuCoffre);
    await controlerPuisFermer(page, modale);
  });

  test("la modale d'une correspondance est conforme et se referme sans rien enregistrer (EF-56)", async ({ page }) => {
    // Arrange
    await page.goto(VF27.chemin);

    // Act
    await page.getByRole("button", { name: L.ajouterCorrespondance }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: L.ajouterCorrespondance });
    await expect(modale.getByRole("combobox").first()).toBeVisible();
    await controlerPuisFermer(page, modale);
  });

  test("la quarantaine d'un chargement dit quoi corriger, puis se referme (EF-56)", async ({ page }) => {
    // Arrange
    await page.goto(VF27.chemin);

    // Act
    await page.getByRole("button", { name: debut(titreVf03(T.quarantaine, X.budgets)) }).first().click();

    // Assert
    const chargements = page.getByRole("region", { name: T.chargements });
    await expect(chargements.getByRole("cell", { name: fin(VF27.budgetRejete) })).toBeVisible();
    await expect(chargements).toContainText(X.motifCentreCouts);
    await controlerPage(page);
    await chargements.getByRole("button", { name: L.fermerQuarantaine }).click();
    await expect(chargements.getByRole("cell", { name: fin(VF27.budgetRejete) })).toBeHidden();
  });

  test("l'écran des budgets date ses données comptables du dernier chargement du connecteur (EF-56)", async ({ page }) => {
    // Act
    await page.goto(VF27.cheminBudgets);

    // Assert
    await expect(page.getByText(X.fraicheurBudgets)).toBeVisible();
    await controlerPage(page);
  });
});
