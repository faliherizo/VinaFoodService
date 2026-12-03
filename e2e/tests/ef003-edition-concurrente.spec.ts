import { expect, test, type Page, type APIRequestContext } from "../src/session";
import { creerCatalogue, modifierCatalogueParAutreSession, valeurUnique } from "../src/api";
import { filtrerListe } from "../src/listes";
import { verifierConformite } from "../src/conformite";
import { EF003 } from "../src/donnees";

const { attendus: ATTENDUS } = EF003;

/**
 * Ouvre la modale de modification d'un catalogue neuf, saisit un libellé anglais, puis fait enregistrer une autre version par
 * une autre session (l'API) : la modale porte désormais une version dépassée.
 */
async function modaleSurVersionDepassee(page: Page, request: APIRequestContext) {
  const code = valeurUnique(EF003.catalogue.gabaritCode);
  const catalogue = await creerCatalogue(request, EF003.tenant, code, EF003.catalogue.libelle);
  await page.goto("/administration/catalogues");
  await filtrerListe(page, code);
  await page.getByRole("button", { name: `Modifier ${code}` }).click();
  const modale = page.getByRole("dialog");
  await modale.getByLabel("Libellé anglais (facultatif)").fill(EF003.saisie.libelleAnglais);
  await modifierCatalogueParAutreSession(request, EF003.tenant, catalogue, EF003.autreSession.libelle);
  return modale;
}

/** EF-003 (DV-2.2, VM-03) — édition concurrente : la seconde écriture est refusée en nommant l'auteur ; la saisie est conservée. */
test.describe("EF-003 — édition concurrente", () => {
  test("l'enregistrement sur une version dépassée nomme l'auteur de la version courante", async ({ page, request }) => {
    // Arrange
    const modale = await modaleSurVersionDepassee(page, request);

    // Act
    await modale.getByRole("button", { name: "Enregistrer les libellés" }).click();

    // Assert
    const alerte = modale.getByRole("alert");
    await expect(alerte).toContainText(ATTENDUS.titre);
    await expect(alerte).toContainText(ATTENDUS.auteur);
    await expect(alerte).toContainText(ATTENDUS.saisieConservee);
    await expect(modale.getByLabel("Libellé anglais (facultatif)")).toHaveValue(EF003.saisie.libelleAnglais);
    await verifierConformite(page);
  });

  test("le rechargement montre la version courante sans effacer la saisie", async ({ page, request }) => {
    // Arrange
    const modale = await modaleSurVersionDepassee(page, request);
    await modale.getByRole("button", { name: "Enregistrer les libellés" }).click();
    await expect(modale.getByRole("alert")).toContainText(ATTENDUS.titre);

    // Act
    await modale.getByRole("button", { name: ATTENDUS.recharger }).click();

    // Assert
    await expect(modale.getByRole("status")).toContainText(ATTENDUS.versionCourante);
    await expect(modale.getByLabel("Libellé anglais (facultatif)")).toHaveValue(EF003.saisie.libelleAnglais);
    await verifierConformite(page);
  });
});
