import { expect, test, type Page } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF47 } from "../src/donnees";

const L = VF47.libelles;

/** La lecture du connecteur (GET seulement) est servie par le serveur, puis présentée comme la stratégie OData. */
async function presenterCommeOData(page: Page): Promise<void> {
  await page.route(VF47.routeConnecteur, async (route) => {
    if (route.request().method() !== "GET") {
      await route.continue();
      return;
    }
    const reponse = await route.fetch();
    const connecteur = await reponse.json() as { readonly reglage: Readonly<Record<string, unknown>> };
    await route.fulfill({ response: reponse, json: { ...connecteur, reglage: { ...connecteur.reglage, protocole: VF47.protocoleOData } } });
  });
}

/**
 * VF-47 — profil OData du connecteur comptable (EF-56, ENF-04, ADR 0175) : section du profil (défaut) et modale de remplacement,
 * dont un nom invalide est refusé sous le champ qu'il nomme. Chaque état est contrôlé à chaque largeur de référence ; rien n'est
 * écrit. Données : `donnees/vf47-profil-odata.json`.
 */
test.describe("VF-47 — profil OData du connecteur comptable", () => {
  test("la section présente le profil par défaut : collections, champs, filtre et envoi du secret (EF-56)", async ({ page }) => {
    // Arrange
    await presenterCommeOData(page);

    // Act
    await page.goto(VF47.chemin);

    // Assert
    const section = page.getByRole("region", { name: L.section, exact: true });
    await expect(section.getByText(L.parDefaut, { exact: true })).toBeVisible();
    await expect(section.getByRole("row", { name: L.ligneBudgets, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("un nom qui n'est pas un identifiant OData est refusé sous son champ ; rien n'est écrit (ENF-04)", async ({ page }) => {
    // Arrange
    await presenterCommeOData(page);
    await page.goto(VF47.chemin);
    await page.getByRole("button", { name: L.modifier, exact: true }).click();
    const modale = page.getByRole("dialog", { name: L.modale });
    await verifierConformite(page);
    await modale.getByLabel(L.budgets, { exact: true }).fill(VF47.nomInvalide);

    // Act
    await modale.getByRole("button", { name: L.enregistrer, exact: true }).click();

    // Assert
    await expect(modale.getByText(VF47.textes.nomInvalide)).toBeVisible();
    await expect(modale.getByLabel(L.budgets, { exact: true })).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
    await modale.getByRole("button", { name: L.fermer, exact: true }).click();
    await expect(page.getByRole("region", { name: L.section, exact: true }).getByText(L.parDefaut, { exact: true })).toBeVisible();
  });
});
