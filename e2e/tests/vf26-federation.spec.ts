import { expect, test, type Page } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF26 } from "../src/donnees";

const { attendus } = VF26;

/**
 * Un groupe provisionné simulé au format du contrat : le jeu de démonstration n'en a pas, et seul le répertoire du client en crée
 * (par SCIM), jamais l'écran.
 */
async function unGroupe(page: Page): Promise<void> {
  await page.route(VF26.routeGroupes, (route) => route.fulfill({ json: { elements: [VF26.groupe], page: 1, taille: 10, total: 1,
    totalPages: 1 } }));
}

/**
 * VF-26 — fédération du tenant (ENF-08 à ENF-10, ADR 0111) : l'écran et chaque modale ouverte sont contrôlés (axe-core,
 * débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est enregistré : aucun jeton n'est émis, la
 * protection reste celle du tenant.
 */
test.describe("VF-26 — fédération et SCIM", () => {
  test("l'écran de la fédération est conforme (ENF-08)", async ({ page }) => {
    // Arrange
    await unGroupe(page);

    // Act
    await page.goto(VF26.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF26.titre })).toBeVisible();
    await expect(page.getByRole("cell", { name: VF26.groupe.nom, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("l'émission du jeton avertit qu'il n'est montré qu'une fois (ENF-08)", async ({ page }) => {
    // Arrange
    await page.goto(VF26.chemin);

    // Act
    await page.getByRole("button", { name: attendus.emettre }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: attendus.titreEmission });
    await expect(modale.getByText(attendus.avertissement)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la liaison des rôles d'un groupe est conforme (ENF-09)", async ({ page }) => {
    // Arrange
    await unGroupe(page);
    await page.goto(VF26.chemin);

    // Act
    await page.getByRole("button", { name: attendus.rolesDuGroupe }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: attendus.titreRoles }).getByRole("group")).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la protection de l'administration est conforme (ENF-10)", async ({ page }) => {
    // Arrange
    await page.goto(VF26.chemin);

    // Act
    await page.getByRole("button", { name: attendus.modifierProtection }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: attendus.titreProtection }).getByLabel(attendus.preuve)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });
});
