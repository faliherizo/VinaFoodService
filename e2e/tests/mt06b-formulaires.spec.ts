import { expect, test } from "../src/session";
import { valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { MT06B } from "../src/donnees";

test.describe("MT-06 b — formulaires d'événement", () => {
  test("l'auteur d'un brouillon ne peut pas le publier (CA-3)", async ({ page }) => {
    // Arrange
    const code = valeurUnique(MT06B.formulaire.gabaritCode);
    await page.goto("/administration/formulaires");
    await page.getByRole("button", { name: "Nouveau formulaire" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(code);
    await modale.getByLabel("Libellé (français)").fill(MT06B.formulaire.libelle);
    await modale.getByLabel("Code du champ").fill("date");
    await modale.getByLabel("Libellé du champ").fill("Date");
    await modale.getByLabel("Type").selectOption("DATE");
    await verifierConformite(page);
    await modale.getByRole("button", { name: "Enregistrer le formulaire" }).click();
    await expect(page.getByRole("dialog")).toBeHidden();

    // Act
    await page.getByRole("button", { name: `Publier ${code}` }).click();

    // Assert
    await expect(page.getByRole("row", { name: new RegExp(`^${code} `) }).getByRole("alert")).toContainText(MT06B.attendus.publicationParAuteur);
    await verifierConformite(page);
  });
});
