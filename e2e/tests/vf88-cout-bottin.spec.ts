import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF05, VF06, VF88 } from "../src/donnees";

const SAUTE = `/planification/recettes/${VF05.sauteId}`;
const L = VF88.libelles;
const X = VF88.textes;

/** Contrôle la page entière : axe-core, débordement horizontal, cibles et superposition. */
async function controlerPage(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

/**
 * VF-88 — coût au bottin et sur la fiche (EF-08), coût de la variante (EF-02) et du lot (EF-05) au camp de démonstration, aux prix
 * du jour. Les montants dépendent des prix en vigueur : seuls les libellés et l'état « Variable » du gabarit sont vérifiés ici ;
 * les montants le sont par les scénarios API d'EF-02 et d'EF-08. Rien n'est écrit.
 */
test.describe("VF-88 — coût au bottin et sur la fiche", () => {
  test("le bottin chiffre la page au site choisi ; le gabarit est « Variable » (EF-08)", async ({ page }) => {
    // Arrange
    await page.goto(VF88.bottin);

    // Act
    await page.getByRole("combobox", { name: L.site }).selectOption({ label: VF06.site });

    // Assert
    await expect(page.getByRole("columnheader", { name: L.coutPortion })).toBeVisible();
    await expect(page.getByRole("row").filter({ hasText: VF05.saute })).toContainText(X.variable);
    await expect(page.getByRole("link", { name: VF05.saute })).toHaveAttribute("href", /\?site=/);
    await controlerPage(page);
  });

  test("la fiche du gabarit suit la variante et met le lot à l'échelle (EF-02, EF-05)", async ({ page }) => {
    // Arrange
    await page.goto(SAUTE);
    const carte = page.getByRole("region", { name: L.carte, exact: true });
    await carte.getByRole("combobox", { name: L.site }).selectOption({ label: VF06.site });
    await page.getByRole("combobox", { name: VF05.libelles.choix }).selectOption(VF05.tofuId);
    await page.getByRole("textbox", { name: L.portions }).fill(X.portions);

    // Act
    await page.getByRole("button", { name: L.appliquer }).click();

    // Assert
    await expect(carte).toContainText(X.varianteTofu);
    await expect(page.getByRole("region", { name: L.echelle })).toContainText(X.lot);
    await controlerPage(page);
  });
});
