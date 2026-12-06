import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF24 } from "../src/donnees";

/** Premier jour du mois civil décalé de `decalage` mois par rapport au jour du tir (AAAA-MM-JJ, heure locale). */
function premierDuMois(decalage: number): string {
  const aujourdhui = new Date();
  const jour = new Date(aujourdhui.getFullYear(), aujourdhui.getMonth() - decalage, 1);
  return `${String(jour.getFullYear())}-${String(jour.getMonth() + 1).padStart(2, "0")}-01`;
}

/** Rapport des deux mois révolus du jeu de démonstration, consolidé par l'axe demandé. */
function cheminCompare(rapport: string, axe: string): string {
  const parametres = new URLSearchParams({ rapport, periodicite: "MENSUELLE", periodeA: premierDuMois(2), periodeB: premierDuMois(1), axe });
  return `${VF24.chemin}?${parametres.toString()}`;
}

/**
 * VF-24 — rapports de coûts (EF-13 à EF-16) : paramètres, comparaison de deux mois par site avec l'attribution des variations,
 * valeur des pertes par menu, période sans donnée, erreur de saisie, exports. Chaque état est contrôlé (axe-core, débordement,
 * cibles, superposition) à chaque largeur de référence ; rien n'est écrit.
 */
test.describe("VF-24 — rapports de coûts", () => {
  test("les paramètres du rapport sont proposés, sans rapport produit", async ({ page }) => {
    // Act
    await page.goto(VF24.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF24.titre })).toBeVisible();
    await expect(page.getByRole("form", { name: VF24.formulaire })).toBeVisible();
    await expect(page.getByRole("button", { name: VF24.exporterCsv })).toHaveCount(0);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la comparaison de deux mois par site présente le graphique, l'attribution des variations et l'évolution (EF-15, EF-16)",
    async ({ page }) => {
      // Act
      await page.goto(cheminCompare("SERVI", "SITE"));

      // Assert
      await expect(page.getByRole("figure", { name: new RegExp(VF24.graphique) })).toBeVisible();
      const tableau = page.getByRole("table", { name: new RegExp(VF24.attribution) });
      await expect(tableau.getByRole("rowheader", { name: VF24.siteDemo })).toBeVisible();
      await expect(page.getByRole("heading", { name: VF24.facteurs })).toBeVisible();
      await expect(page.getByRole("heading", { level: 2, name: VF24.evolution })).toBeVisible();
      await verifierConformite(page);
      await verifierSansSuperposition(page, "main");
    });

  test("la valeur des pertes se compare par menu, sans attribution (EF-14)", async ({ page }) => {
    // Act
    await page.goto(cheminCompare("PERTES", "MENU"));

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF24.titre })).toBeVisible();
    await expect(page.getByRole("table", { name: new RegExp(VF24.attribution) })).toHaveCount(0);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une période sans donnée l'annonce (EF-13)", async ({ page }) => {
    // Act
    await page.goto(VF24.cheminAucuneDonnee);

    // Assert
    await expect(page.getByText(VF24.aucuneDonnee)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une période A manquante est nommée sous son champ, sans rien demander", async ({ page }) => {
    // Arrange
    await page.goto(VF24.chemin);
    const formulaire = page.getByRole("form", { name: VF24.formulaire });
    await formulaire.getByLabel(VF24.periodeA).fill("");

    // Act
    await formulaire.getByRole("button", { name: VF24.produire }).click();

    // Assert
    await expect(formulaire.getByText(VF24.requis)).toBeVisible();
    await expect(formulaire.getByLabel(VF24.periodeA)).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le rapport produit s'exporte en CSV", async ({ page }) => {
    // Arrange
    await page.goto(cheminCompare("SERVI", "SITE"));
    await expect(page.getByRole("table", { name: new RegExp(VF24.attribution) })).toBeVisible();
    const telechargement = page.waitForEvent("download");

    // Act
    await page.getByRole("button", { name: VF24.exporterCsv }).click();

    // Assert
    expect((await telechargement).suggestedFilename()).toMatch(/\.csv$/);
  });

  test("le rapport produit s'exporte en PDF", async ({ page }) => {
    // Arrange
    await page.goto(cheminCompare("SERVI", "SITE"));
    await expect(page.getByRole("table", { name: new RegExp(VF24.attribution) })).toBeVisible();
    const telechargement = page.waitForEvent("download");

    // Act
    await page.getByRole("button", { name: VF24.exporterPdf }).click();

    // Assert
    expect((await telechargement).suggestedFilename()).toMatch(/\.pdf$/);
  });
});
