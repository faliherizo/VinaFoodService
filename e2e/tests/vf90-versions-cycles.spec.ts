import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF08, VF90 } from "../src/donnees";

const L = VF90.libelles;
const X = VF90.textes;

/** Contrôle la page entière : axe-core, débordement horizontal, cibles et superposition. */
async function controlerPage(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page, "main");
}

/**
 * VF-90 — versions d'un cycle approuvé, retour commenté par repas, portée des règles, au camp de démonstration. Rien n'est écrit :
 * créer une version, retourner un cycle et figer les règles sont vérifiés par les scénarios API d'EF-27 et d'EF-20.
 */
test.describe("VF-90 — versions, retours par repas et portée des règles", () => {
  test("un cycle approuvé offre de créer sa nouvelle version et dit quelles règles le contrôlent (EF-18, EF-20)", async ({ page }) => {
    // Act
    await page.goto(`/planification/cycles/${VF08.cycleApprouveId}`);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF08.cycleApprouve })).toBeVisible();
    await expect(page.getByRole("button", { name: L.nouvelleVersion })).toBeVisible();
    await expect(page.getByRole("region", { name: VF08.controlesTitre })).toContainText(X.reglesActives);
    await controlerPage(page);
  });

  test("le retour d'un cycle en validation commente un repas, sans rien envoyer (EF-27)", async ({ page }) => {
    // Arrange
    await page.goto(`/planification/cycles/${VF08.cycleEnValidationId}`);
    await page.getByRole("button", { name: VF08.retourner }).click();
    const modale = page.getByRole("dialog", { name: VF08.titreRetour });

    // Act
    await modale.getByRole("button", { name: L.ajouterCellule }).click();

    // Assert
    const cellule = modale.getByRole("group", { name: L.cellule });
    await expect(cellule.getByRole("combobox", { name: L.jour })).toBeVisible();
    await expect(cellule.getByRole("combobox", { name: L.typeRepas })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("une règle s'ajoute pour tous les sites ou pour un type de site (EF-20)", async ({ page }) => {
    // Arrange
    await page.goto(VF08.reglesChemin);

    // Act
    await page.getByRole("button", { name: VF08.ajouterRegle }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: VF08.titreAjoutRegle });
    await expect(modale.getByRole("combobox", { name: L.portee })).toContainText(X.tousLesSites);
    await expect(page.getByRole("columnheader", { name: X.colonnePortee, exact: true })).toBeAttached();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("une nouvelle version nomme sa version précédente dans le bandeau des versions (EF-18)", async ({ page }) => {
    // Act
    await page.goto(`/planification/cycles/${VF90.cycleNouvelleVersionId}`);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: X.cycleLignee })).toBeVisible();
    await expect(page.getByText(X.numeroVersion2, { exact: true })).toBeVisible();
    await expect(page.getByRole("link", { name: L.precedente })).toHaveAttribute("href", `/planification/cycles/${VF90.cycleRemplaceId}`);
    await controlerPage(page);
  });

  test("un cycle remplacé le dit et mène à sa nouvelle version, sans offrir d'en créer une autre (EF-18)", async ({ page }) => {
    // Act
    await page.goto(`/planification/cycles/${VF90.cycleRemplaceId}`);

    // Assert
    await expect(page.getByText(X.etatRemplace, { exact: true })).toBeVisible();
    await expect(page.getByRole("link", { name: L.suivante })).toBeVisible();
    await expect(page.getByRole("button", { name: L.nouvelleVersion })).toHaveCount(0);
    await controlerPage(page);
  });
});
