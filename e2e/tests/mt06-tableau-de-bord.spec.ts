import { expect, test } from "../src/session";
import { verifierConformite } from "../src/conformite";
import { MT06 } from "../src/donnees";

/**
 * MT-06 a — l'ordre du tableau de bord suit la composition du tenant (CA-2). Le scénario converge (l'indicateur est monté
 * jusqu'en tête, quel que soit l'état laissé par un tir parallèle) : aucune remise à zéro qui gênerait les autres largeurs.
 */
test.describe("MT-06 a — tableau de bord adapté au tenant", () => {
  test("l'indicateur monté en tête s'affiche en premier sur le tableau de bord (CA-2)", async ({ page }) => {
    // Arrange
    await page.goto("/administration/tableau-de-bord");
    const composition = page.getByRole("region", { name: "Indicateurs retenus" });
    const monter = composition.getByRole("button", { name: `Monter « ${MT06.libelles.CONNECTEURS_ACTIFS} »` });
    while (await monter.isEnabled()) await monter.click();
    await verifierConformite(page);

    // Act
    await composition.getByRole("button", { name: "Enregistrer le tableau de bord" }).click();

    // Assert
    await expect(composition).toContainText(MT06.attendus.propre);
    await page.goto("/");
    await expect(page.getByRole("list", { name: "Indicateurs de la portée" }).getByRole("listitem").first()).toContainText(MT06.attendus.premier);
    await verifierConformite(page);
  });
});
