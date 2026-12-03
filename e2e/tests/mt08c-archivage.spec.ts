import { expect, test } from "../src/session";
import { verifierConformite } from "../src/conformite";
import { MT08C } from "../src/donnees";

/**
 * MT-08 c — disposition des archives cliniques : la demande est confirmée en modale et reste en attente ; la personne qui l'a demandée
 * ne peut pas l'approuver (CA-2). L'archivage et la destruction approuvée sont prouvés en intégration (fonctions de base, ADR 0031).
 */
test.describe("MT-08 c — archivage et disposition", () => {
  test("une disposition demandée attend l'approbation d'une autre personne (CA-2)", async ({ page }) => {
    // Arrange
    await page.goto("/administration/retention");
    await page.getByRole("button", { name: `Demander la disposition — ${MT08C.categorie}` }).click();
    const demande = page.getByRole("dialog", { name: `Demander la disposition — ${MT08C.categorie}` });
    await verifierConformite(page);
    await demande.getByRole("button", { name: "Demander" }).click();
    await expect(demande).toBeHidden();
    await expect(page.getByRole("cell", { name: MT08C.attendus.enAttente }).first()).toBeVisible();
    await page.getByRole("button", { name: `Approuver la disposition — ${MT08C.categorie}` }).first().click();
    const approbation = page.getByRole("dialog", { name: `Approuver la disposition — ${MT08C.categorie}` });

    // Act
    await approbation.getByRole("button", { name: "Approuver et détruire" }).click();

    // Assert
    await expect(approbation.getByText(MT08C.attendus.memePersonne)).toBeVisible();
    await verifierConformite(page);
  });

  test("l'archive se consulte par sa propre permission", async ({ page }) => {
    // Act
    await page.goto("/administration/archives");

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: "Archives" })).toBeVisible();
    await expect(page.getByRole("form", { name: "Filtrer l'archive" })).toBeVisible();
    await verifierConformite(page);
  });
});
