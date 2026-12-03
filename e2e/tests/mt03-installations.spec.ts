import { expect, test } from "../src/session";
import { ADRESSE_API, creerInstallation, jeton, valeurUnique } from "../src/api";
import { filtrerListe } from "../src/listes";
import { verifierConformite } from "../src/conformite";
import { MT03 } from "../src/donnees";

const { creation: CREATION, doublon: DOUBLON, fermeture: FERMETURE } = MT03;

/** MT-03 — installations et unités : critères CA-1 à CA-4 et CA-6 (console d'administration du tenant). */
test.describe("MT-03 — installations et unités", () => {
  test(`${CREATION.cas} : créée dans la modale, listée active (CA-1)`, async ({ page }) => {
    // Arrange
    const code = valeurUnique(CREATION.gabaritCode);
    await page.goto("/administration/installations");
    await page.getByRole("button", { name: "Nouvelle installation" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(code);
    await modale.getByLabel("Nom", { exact: true }).fill(CREATION.nom);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Enregistrer l'installation" }).click();

    // Assert
    await filtrerListe(page, code);
    const ligne = page.getByRole("row", { name: new RegExp(`^${code} — `) });
    await expect(ligne).toContainText(MT03.attendus.active);
    await expect(modale).toBeHidden();
    await verifierConformite(page);
  });

  test(`${DOUBLON.cas} : un code déjà utilisé est refusé avec un message qui dit quoi corriger (CA-2)`, async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(DOUBLON.gabaritCode);
    await creerInstallation(request, MT03.tenant, code, DOUBLON.nom);
    await page.goto("/administration/installations");
    await page.getByRole("button", { name: "Nouvelle installation" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(code);
    await modale.getByLabel("Nom", { exact: true }).fill(DOUBLON.nom);

    // Act
    await modale.getByRole("button", { name: "Enregistrer l'installation" }).click();

    // Assert
    await expect(modale.getByRole("alert")).toContainText(MT03.attendus.codeDejaUtilise);
    await verifierConformite(page);
  });

  test(`${CREATION.cas} : une unité ajoutée apparaît dans l'installation (CA-3)`, async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(CREATION.gabaritCode);
    const unite = valeurUnique(MT03.unite.gabaritCode);
    await creerInstallation(request, MT03.tenant, code, CREATION.nom);
    await page.goto("/administration/installations");
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Unités de ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(unite);
    await modale.getByLabel("Nom", { exact: true }).fill(MT03.unite.nom);

    // Act
    await modale.getByRole("button", { name: "Ajouter l'unité" }).click();

    // Assert
    await expect(modale.getByRole("list")).toContainText(`${unite} — ${MT03.unite.nom}`);
    await verifierConformite(page);
  });

  test(`${FERMETURE.cas} : fermée dans la modale, l'installation devient inactive et refuse toute unité (CA-4)`, async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(FERMETURE.gabaritCode);
    await creerInstallation(request, MT03.tenant, code, FERMETURE.nom);
    await page.goto("/administration/installations");
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Fermer ${code}` }).click();
    await page.getByRole("dialog").getByLabel("Date de fermeture").fill(MT03.dateFermeture);

    // Act
    await page.getByRole("dialog").getByRole("button", { name: "Fermer l'installation" }).click();

    // Assert
    await expect(page.getByRole("row", { name: new RegExp(`^${code} — `) })).toContainText(MT03.attendus.inactive);
    await page.getByRole("button", { name: `Unités de ${code}` }).click();
    await expect(page.getByRole("dialog")).toContainText(MT03.attendus.installationFermee);
    await verifierConformite(page);
  });

  test("une installation d'un autre tenant est introuvable, ses unités comprises (CA-6)", async ({ request }) => {
    // Arrange
    const id = await creerInstallation(request, MT03.tenantVoisin, valeurUnique(FERMETURE.gabaritCode), FERMETURE.nom);

    // Act
    const reponse = await request.get(`${ADRESSE_API}/api/v1/installations/${id}/unites`, {
      headers: { Authorization: `Bearer ${jeton(MT03.tenant)}` },
    });

    // Assert
    expect(reponse.status()).toBe(404);
  });
});
