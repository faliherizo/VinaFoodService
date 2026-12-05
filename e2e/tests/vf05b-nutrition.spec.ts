import type { Locator, Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF05, VF05B } from "../src/donnees";

const SAUTE = `/planification/recettes/${VF05.sauteId}`;
const L = VF05B.libelles;
const X = VF05B.textes;

/**
 * Contrôle la page : axe-core, débordement horizontal, cibles et superposition ; `racine` restreint la superposition au contenu d'une
 * modale ouverte, qui recouvre la page par construction.
 */
async function controlerPage(page: Page, racine?: string): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page, racine);
}

function carte(page: Page): Locator {
  return page.getByRole("region", { name: L.carte });
}

function energie(page: Page): Locator {
  return carte(page).getByRole("row").filter({ has: page.getByRole("rowheader", { name: L.energie, exact: true }) });
}

/**
 * Le tenant de démonstration a désigné son unité « gramme » : la lecture de la valeur nutritive est relue sans elle, pour contrôler
 * l'état « non désignée » et sa modale sans rien écrire.
 */
async function simulerUniteNonDesignee(page: Page): Promise<void> {
  await page.route("**/api/v1/recette/recettes/*/versions/*/nutrition*", async (route) => {
    const reponse = await route.fetch();
    const corps = { ...(await reponse.json() as Record<string, unknown>), uniteMasseDesignee: false, nutriments: [], exclus: [] };
    await route.fulfill({ response: reponse, json: corps });
  });
}

async function ouvrirGabarit(page: Page): Promise<void> {
  await page.goto(SAUTE);
  await expect(page.getByRole("heading", { level: 1, name: VF05.saute })).toBeVisible();
  await expect(energie(page)).toBeVisible();
}

/**
 * VF-05b — valeur nutritive de la recette (EF-30, EF-02) : la fiche du gabarit de démonstration présente la valeur par portion,
 * arrondie pour l'étiquette ; une variante la recalcule, et une denrée sans valeurs est nommée plutôt que comptée à 0
 * (ADR 0118). Contrôlé à chaque largeur de référence ; rien n'est écrit. Données de `donnees/vf05b-nutrition.json`.
 */
test.describe("VF-05b — valeur nutritive", () => {
  test("la fiche présente la valeur nutritive par portion, arrondie, avec ses normes (EF-30)", async ({ page }) => {
    // Act
    await ouvrirGabarit(page);

    // Assert
    await expect(carte(page).getByRole("table")).toContainText(X.parPortion);
    await expect(energie(page)).toContainText(X.energiePoulet);
    await expect(carte(page)).toContainText(X.normes);
    await controlerPage(page);
  });

  test("la variante au tofu recalcule la valeur nutritive sans modifier la recette (EF-02, EF-30)", async ({ page }) => {
    // Arrange
    await ouvrirGabarit(page);

    // Act
    await page.getByRole("combobox", { name: VF05.libelles.choix }).selectOption(VF05.tofuId);

    // Assert
    await expect(energie(page)).toContainText(X.energieTofu);
    await controlerPage(page);
  });

  test("la variante à la dinde, sans valeurs au catalogue, est dite incomplète et la dinde nommée (EF-30)", async ({ page }) => {
    // Arrange
    await ouvrirGabarit(page);

    // Act
    await page.getByRole("combobox", { name: VF05.libelles.choix }).selectOption(VF05.dindeId);

    // Assert
    await expect(energie(page)).toContainText(X.incompletDinde);
    await expect(carte(page).getByRole("heading", { name: L.exclus })).toBeVisible();
    await expect(carte(page).getByRole("listitem").filter({ hasText: X.dindeExclue })).toBeVisible();
    await controlerPage(page);
  });

  test("sans unité « gramme » désignée, la carte le dit et offre la désignation (EF-30)", async ({ page }) => {
    // Arrange
    await simulerUniteNonDesignee(page);

    // Act
    await page.goto(SAUTE);

    // Assert
    await expect(carte(page)).toContainText(X.nonDesignee);
    await expect(carte(page).getByRole("button", { name: L.designer })).toBeVisible();
    await controlerPage(page);
  });

  test("la modale de désignation de l'unité « gramme » reste conforme, puis se ferme sans rien écrire (EF-30)", async ({ page }) => {
    // Arrange
    await simulerUniteNonDesignee(page);
    await page.goto(SAUTE);
    const designer = carte(page).getByRole("button", { name: L.designer });

    // Act
    await designer.click();

    // Assert
    const dialogue = page.getByRole("dialog", { name: L.modale });
    await expect(dialogue.getByRole("combobox", { name: L.uniteMasse })).toBeVisible();
    await controlerPage(page, "dialog[open]");
    await dialogue.getByRole("button", { name: L.fermer }).click();
    await expect(dialogue).toBeHidden();
  });
});
