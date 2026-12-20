import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF51 } from "../src/donnees";

/** Premier jour du mois civil décalé de `decalage` mois par rapport au jour du tir (AAAA-MM-JJ, heure locale). */
function premierDuMois(decalage: number): string {
  const aujourdhui = new Date();
  const jour = new Date(aujourdhui.getFullYear(), aujourdhui.getMonth() - decalage, 1);
  return `${String(jour.getFullYear())}-${String(jour.getMonth() + 1).padStart(2, "0")}-01`;
}

/** Rapport des deux mois révolus du jeu de démonstration, consolidé par l'axe demandé. */
function cheminCompare(rapport: string, axe: string): string {
  const parametres = new URLSearchParams({ rapport, periodicite: "MENSUELLE", periodeA: premierDuMois(2), periodeB: premierDuMois(1), axe });
  return `${VF51.chemin}?${parametres.toString()}`;
}

/** Rapport d'un mois, sans comparaison : le mois en cours par défaut. */
function cheminSimple(rapport: string, axe: string, periodeA: string = premierDuMois(0)): string {
  const parametres = new URLSearchParams({ rapport, periodicite: "MENSUELLE", periodeA, axe });
  return `${VF51.chemin}?${parametres.toString()}`;
}

/**
 * VF-51 — rapports comptables (EF-13 à EF-16) dans l'écran des rapports de VF-24 : choix du rapport et de ses seuls axes, achats
 * par fournisseur, valeur de l'inventaire comparée, coût par convive et ses facteurs. Chaque état est contrôlé (axe-core,
 * débordement, cibles, superposition) à chaque largeur de référence ; rien n'est écrit.
 */
test.describe("VF-51 — rapports comptables", () => {
  test("les achats offrent le fournisseur et la famille d'aliments, pas le menu", async ({ page }) => {
    // Arrange
    await page.goto(VF51.chemin);
    const formulaire = page.getByRole("form", { name: VF51.formulaire });

    // Act
    await formulaire.getByLabel(VF51.rapport, { exact: true }).selectOption({ label: VF51.achats });

    // Assert
    const axe = formulaire.getByLabel(VF51.axe);
    await expect(axe.getByRole("option", { name: VF51.fournisseur, exact: true })).toHaveCount(1);
    await expect(axe.getByRole("option", { name: VF51.famille, exact: true })).toHaveCount(1);
    await expect(axe.getByRole("option", { name: VF51.menu, exact: true })).toHaveCount(0);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("les achats du mois se présentent par fournisseur, en montant seul (EF-13)", async ({ page }) => {
    // Act
    // Mois fixé par les données : la seule réception attestée de la démonstration est datée (30 novembre 2026).
    await page.goto(cheminSimple("ACHATS", "FOURNISSEUR", VF51.moisAchats));

    // Assert
    await expect(page.getByRole("heading", { level: 2, name: new RegExp(VF51.achats) })).toBeVisible();
    await expect(page.getByRole("heading", { name: VF51.facteurs })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la valeur de l'inventaire se compare entre deux mois (EF-14)", async ({ page }) => {
    // Act
    await page.goto(cheminCompare("VALEUR_INVENTAIRE", "SITE"));

    // Assert
    await expect(page.getByRole("heading", { level: 2, name: new RegExp(VF51.valeurInventaire) })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le coût par convive nomme sa méthode et compte les présences (EF-13)", async ({ page }) => {
    // Act
    await page.goto(cheminSimple("COUT_CONVIVE", "SITE"));

    // Assert
    await expect(page.getByRole("heading", { level: 2, name: new RegExp(VF51.coutConvive) })).toBeVisible();
    await expect(page.getByText(new RegExp(`^${VF51.methodeCoutConvive}`))).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la valeur de l'inventaire s'exporte en CSV (EF-16)", async ({ page }) => {
    // Arrange
    await page.goto(cheminCompare("VALEUR_INVENTAIRE", "SITE"));
    await expect(page.getByRole("heading", { level: 2, name: new RegExp(VF51.valeurInventaire) })).toBeVisible();
    const telechargement = page.waitForEvent("download");

    // Act
    await page.getByRole("button", { name: VF51.exporterCsv }).click();

    // Assert
    expect((await telechargement).suggestedFilename()).toMatch(/\.csv$/);
  });
});
