import { readFile } from "node:fs/promises";
import { expect, test, type APIRequestContext, type Page } from "../src/session";
import { catalogueFixe, creerValeur, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { MT05 } from "../src/donnees";
import { allerJusqua } from "../src/listes";
import { joursAvant } from "../src/aides";

/** Une valeur ajoutée par l'API (commande de configuration journalisée) ; rend son identifiant. */
async function modifierLaConfiguration(request: APIRequestContext): Promise<string> {
  const catalogue = await catalogueFixe(request, MT05.tenant, MT05.catalogue.code, MT05.catalogue.libelle);
  return creerValeur({ api: request, tenant: MT05.tenant, catalogue }, valeurUnique(MT05.valeur.gabaritCode), MT05.valeur.libelle);
}

/** Journal filtré sur la famille, ligne de l'objet cherchée de page en page (des tirs parallèles ajoutent des entrées). */
async function ligneDe(page: Page, objet: string) {
  await page.goto("/administration/journal");
  const filtres = page.getByRole("form", { name: "Filtrer le journal" });
  await filtres.getByLabel("Famille").fill(MT05.famille);
  await filtres.getByRole("button", { name: "Filtrer" }).click();
  const ligne = page.getByRole("row", { name: new RegExp(`${objet} — version 1`) });
  await allerJusqua(page.getByRole("main"), ligne);
  return ligne;
}

test.describe("MT-05 — journal de configuration", () => {
  test("une modification de configuration apparaît au journal avec son domaine, son objet et sa version (CA-1, CA-3)",
    async ({ page, request }) => {
      // Arrange
      const valeur = await modifierLaConfiguration(request);
      const ligne = await ligneDe(page, valeur);

      // Act
      await ligne.getByRole("button", { name: /^Versions/ }).click();

      // Assert
      await expect(ligne).toContainText(MT05.attendus.domaine);
      await expect(page.getByRole("dialog")).toContainText(MT05.attendus.premiereVersion);
      await verifierConformite(page);
    });

  test("la chaîne du journal est déclarée intègre (CA-4)", async ({ page, request }) => {
    // Arrange
    await modifierLaConfiguration(request);
    await page.goto("/administration/journal");

    // Act
    await page.getByRole("button", { name: "Vérifier l'intégrité" }).click();

    // Assert
    await expect(page.getByText(new RegExp(MT05.attendus.integre))).toBeVisible();
    await verifierConformite(page);
  });

  test("le journal d'une période s'exporte en CSV avec la vérification de la chaîne (CA-5)", async ({ page, request }) => {
    // Arrange
    const valeur = await modifierLaConfiguration(request);
    await page.goto("/administration/journal");
    await page.getByRole("button", { name: "Exporter le journal" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Premier jour").fill(joursAvant(1));
    await modale.getByLabel("Dernier jour").fill(joursAvant(0));
    await modale.getByLabel("Format").selectOption("CSV");
    await verifierConformite(page);
    const telechargement = page.waitForEvent("download");

    // Act
    await modale.getByRole("button", { name: "Exporter" }).click();

    // Assert
    const fichier = await telechargement;
    expect(fichier.suggestedFilename()).toMatch(new RegExp(MT05.attendus.fichier));
    const contenu = await readFile(await fichier.path(), "utf8");
    expect(contenu).toContain("\"chaine_integre\";\"true\"");
    expect(contenu).toContain(valeur);
  });
});
