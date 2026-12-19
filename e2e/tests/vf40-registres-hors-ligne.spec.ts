import type { Page } from "../src/session";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF40 } from "../src/donnees";

/** Données du site téléchargées, augmentées des registres fictifs (production, congélation, lots, lieux). */
async function registresSimules(page: Page): Promise<void> {
  await page.route(VF40.routePaquet, async (route) => {
    const reponse = await route.fetch();
    const paquet = await reponse.json() as Record<string, unknown>;
    await route.fulfill({ response: reponse, json: { ...paquet, ...VF40.registres } });
  });
}

async function telecharger(page: Page): Promise<void> {
  await page.goto(VF40.cheminSynchronisation);
  await page.getByLabel(VF40.libelles.choixSite).selectOption({ label: VF40.site });
  await page.getByRole("button", { name: VF40.libelles.telecharger }).click();
  await expect(page.getByText(VF40.textes.validite)).toBeVisible();
}

/**
 * VF-40 — registres hors ligne et durée hors ligne (EF-38, EF-58, ENF-15) : chaque état est contrôlé (axe-core, débordement,
 * cibles ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est écrit : les registres viennent d'une route simulée, la
 * saisie reste en attente hors ligne, la durée hors bornes est refusée.
 */
test.describe("VF-40 — registres hors ligne et durée hors ligne", () => {
  test("les registres du site s'ajoutent à la saisie hors ligne (EF-38)", async ({ page }) => {
    // Arrange
    await registresSimules(page);

    // Act
    await telecharger(page);

    // Assert
    for (const formulaire of [VF40.libelles.formulaireProduction, VF40.libelles.formulaireSurplus, VF40.libelles.formulaireCongelation,
      VF40.libelles.formulaireSortie, VF40.libelles.formulaireLot]) {
      await expect(page.getByRole("form", { name: formulaire })).toBeVisible();
    }
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });

  test("hors ligne, la production saisie reste en attente sur la tablette (EF-38, ENF-15)", async ({ page }) => {
    // Arrange
    await registresSimules(page);
    await telecharger(page);
    await page.context().setOffline(true);
    await expect(page.getByRole("region", { name: VF40.libelles.region })).toContainText(VF40.textes.horsLigne);
    const production = page.getByRole("form", { name: VF40.libelles.formulaireProduction });
    await production.getByLabel(VF40.libelles.portionsProduites).fill(VF40.portionsProduites);

    // Act
    await production.getByRole("button", { name: VF40.libelles.enregistrerProduction }).click();

    // Assert
    await expect(page.getByRole("cell", { name: VF40.textes.metsEnAttente })).toBeVisible();
    await expect(page.getByRole("cell", { name: VF40.textes.enAttente })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page);
  });

  test("la durée hors ligne présente sa valeur et ses bornes (EF-58)", async ({ page }) => {
    // Act
    await page.goto(VF40.cheminParametres);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF40.libelles.titreParametres })).toBeVisible();
    await expect(page.getByLabel(VF40.libelles.duree)).not.toHaveValue("");
    await expect(page.getByText(VF40.textes.bornes)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une durée hors bornes est refusée sous son champ (EF-58)", async ({ page }) => {
    // Arrange
    await page.goto(VF40.cheminParametres);
    await page.getByLabel(VF40.libelles.duree).fill(VF40.dureeHorsBornes);

    // Act
    await page.getByRole("button", { name: VF40.libelles.enregistrerDuree }).click();

    // Assert
    await expect(page.getByText(VF40.textes.dureeInvalide)).toBeVisible();
    await expect(page.getByLabel(VF40.libelles.duree)).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
