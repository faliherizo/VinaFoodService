import { expect, test } from "../src/session";
import { ADRESSE_API, creerInstallation, creerRegion, jeton, valeurUnique } from "../src/api";
import { filtrerListe } from "../src/listes";
import { verifierConformite } from "../src/conformite";
import { MT03 } from "../src/donnees";

const { creation: CREATION, doublon: DOUBLON, fermeture: FERMETURE } = MT03;

/** VF-01a — régions, sites et lieux de stockage (console d'administration du tenant), chaque modale contrôlée par axe-core. */
test.describe("VF-01a — régions, sites et lieux de stockage", () => {
  test("une région créée dans la modale est listée (CA-1)", async ({ page }) => {
    // Arrange
    const region = valeurUnique(MT03.region.gabaritCode);
    await page.goto("/administration/installations");
    await page.getByRole("button", { name: "Régions" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(region);
    await modale.getByLabel("Nom", { exact: true }).fill(MT03.region.nom);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Ajouter la région" }).click();

    // Assert
    await expect(modale.getByRole("list")).toContainText(`${region} — ${MT03.region.nom}`);
    await verifierConformite(page);
  });

  test(`${CREATION.cas} : créé dans une région, avec fuseau et capacité, listé actif (CA-2)`, async ({ page, request }) => {
    // Arrange
    const region = valeurUnique(MT03.region.gabaritCode);
    const code = valeurUnique(CREATION.gabaritCode);
    await creerRegion(request, MT03.tenant, region, MT03.region.nom);
    await page.goto("/administration/installations");
    await page.getByRole("button", { name: "Nouveau site" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(code);
    await modale.getByLabel("Nom", { exact: true }).fill(CREATION.nom);
    await modale.getByLabel("Région (facultatif)").selectOption({ label: `${region} — ${MT03.region.nom}` });
    await modale.getByLabel("Fuseau horaire").selectOption(MT03.implantation.fuseau);
    await modale.getByLabel("Capacité (couverts par repas, facultatif)").fill(MT03.implantation.capacite);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Enregistrer le site" }).click();

    // Assert
    await expect(modale).toBeHidden();
    await filtrerListe(page, code);
    const ligne = page.getByRole("row", { name: new RegExp(`^${code} — `) });
    await expect(ligne).toContainText(`${region} — ${MT03.region.nom}${MT03.implantation.attendu}`);
    await expect(ligne).toContainText(MT03.attendus.active);
    await verifierConformite(page);
  });

  test(`${DOUBLON.cas} : un code déjà utilisé est refusé avec un message qui dit quoi corriger`, async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(DOUBLON.gabaritCode);
    await creerInstallation(request, MT03.tenant, code, DOUBLON.nom);
    await page.goto("/administration/installations");
    await page.getByRole("button", { name: "Nouveau site" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(code);
    await modale.getByLabel("Nom", { exact: true }).fill(DOUBLON.nom);

    // Act
    await modale.getByRole("button", { name: "Enregistrer le site" }).click();

    // Assert
    await expect(modale.getByRole("alert")).toContainText(MT03.attendus.codeDejaUtilise);
    await verifierConformite(page);
  });

  test(`${CREATION.cas} : un lieu de stockage ouvert apparaît dans le site (CA-3)`, async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(CREATION.gabaritCode);
    const lieu = valeurUnique(MT03.lieu.gabaritCode);
    await creerInstallation(request, MT03.tenant, code, CREATION.nom);
    await page.goto("/administration/installations");
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Lieux de stockage de ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(lieu);
    await modale.getByLabel("Nom", { exact: true }).fill(MT03.lieu.nom);

    // Act
    await modale.getByRole("button", { name: "Ouvrir le lieu de stockage" }).click();

    // Assert
    await expect(modale.getByRole("list")).toContainText(`${lieu} — ${MT03.lieu.nom}`);
    await verifierConformite(page);
  });

  test("les paramètres proposent les deux catalogues à désigner (CA-4)", async ({ page }) => {
    // Arrange
    await page.goto("/administration/installations");

    // Act
    await page.getByRole("button", { name: "Paramètres" }).click();

    // Assert
    const modale = page.getByRole("dialog");
    await expect(modale.getByLabel("Catalogue des types de site")).toBeVisible();
    await expect(modale.getByLabel("Catalogue des types de lieu de stockage")).toBeVisible();
    await verifierConformite(page);
  });

  test(`${FERMETURE.cas} : fermé dans la modale, le site devient inactif et refuse tout lieu de stockage`, async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(FERMETURE.gabaritCode);
    await creerInstallation(request, MT03.tenant, code, FERMETURE.nom);
    await page.goto("/administration/installations");
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Fermer ${code}` }).click();
    await page.getByRole("dialog").getByLabel("Date de fermeture").fill(MT03.dateFermeture);

    // Act
    await page.getByRole("dialog").getByRole("button", { name: "Fermer le site" }).click();

    // Assert
    await expect(page.getByRole("row", { name: new RegExp(`^${code} — `) })).toContainText(MT03.attendus.inactive);
    await page.getByRole("button", { name: `Lieux de stockage de ${code}` }).click();
    await expect(page.getByRole("dialog")).toContainText(MT03.attendus.installationFermee);
    await verifierConformite(page);
  });

  test("un site d'un autre tenant est introuvable, ses lieux de stockage compris (CA-6)", async ({ request }) => {
    // Arrange
    const id = await creerInstallation(request, MT03.tenantVoisin, valeurUnique(FERMETURE.gabaritCode), FERMETURE.nom);

    // Act
    const reponse = await request.get(`${ADRESSE_API}/api/v1/installations/${id}/lieux-stockage`, {
      headers: { Authorization: `Bearer ${jeton(MT03.tenant)}` },
    });

    // Assert
    expect(reponse.status()).toBe(404);
  });
});
