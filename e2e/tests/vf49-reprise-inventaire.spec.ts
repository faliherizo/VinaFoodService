import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF49 } from "../src/donnees";

const L = VF49.libelles;
const X = VF49.textes;

/** Contrôle la page entière : axe-core, débordement horizontal, cibles et superposition. */
async function controlerPage(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

/**
 * VF-49 — reprise de l'inventaire d'ouverture (EF-59) : le type publié par l'inventaire apparaît en gabarit et au dépôt ; un fichier
 * qui vise le camp de démonstration, déjà exploité, est rejeté et le rapport dit pourquoi. Rien n'est écrit ; contrôlé à chaque
 * largeur de référence. Libellés et fichier fictifs : `donnees/vf49-reprise-inventaire.json`.
 */
test.describe("VF-49 — reprise de l'inventaire d'ouverture", () => {
  test("le gabarit de l'inventaire d'ouverture est proposé avec ses colonnes (EF-59)", async ({ page }) => {
    // Act
    await page.goto(VF49.chemin);

    // Assert
    await expect(page.getByRole("button", { name: L.telechargerGabarit, exact: true })).toBeVisible();
    await expect(page.getByText(X.colonnes)).toBeVisible();
    await controlerPage(page);
  });

  test("un inventaire d'ouverture d'un site déjà exploité est rejeté, rapport à l'appui (EF-59)", async ({ page }) => {
    // Arrange
    await page.goto(VF49.chemin);
    await page.getByLabel(L.type).selectOption({ label: L.typeOuverture });
    await page.getByLabel(L.fichier).setInputFiles({ name: VF49.fichierSiteExploite.nom, mimeType: "text/csv",
      buffer: Buffer.from(VF49.fichierSiteExploite.contenu, "utf8") });

    // Act
    await page.getByRole("button", { name: L.valider }).click();

    // Assert
    const verdict = page.getByRole("region", { name: L.nouveauLot }).getByRole("status");
    await expect(verdict).toContainText(X.verdict);
    await expect(verdict).toContainText(X.rejete);
    await verdict.getByRole("button").click();
    await expect(page.getByText(X.siteEnExploitation)).toBeVisible();
    await controlerPage(page);
  });
});
