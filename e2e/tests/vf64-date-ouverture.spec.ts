import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF64 } from "../src/donnees";

const L = VF64.libelles;
const X = VF64.textes;

/** Jour civil de la plateforme (AAAA-MM-JJ), à son fuseau : jamais futur ni d'une période close. */
function aujourdhui(): string {
  return new Intl.DateTimeFormat("en-CA", { timeZone: "America/Toronto", year: "numeric", month: "2-digit", day: "2-digit" }).format(new Date());
}

async function deposer(page: Page, date: string): Promise<void> {
  await page.goto(VF64.chemin);
  await page.getByLabel(L.type).selectOption({ label: L.typeOuverture });
  await page.getByLabel(L.fichier).setInputFiles({ name: VF64.fichier.nom, mimeType: "text/csv",
    buffer: Buffer.from(VF64.fichier.contenu, "utf8") });
  await page.getByLabel(L.date).fill(date);
  await page.getByRole("button", { name: L.valider }).click();
}

/** Contrôle la page entière : axe-core, débordement horizontal, cibles et superposition. */
async function controlerPage(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

/**
 * VF-64 — date d'ouverture saisie à la reprise de l'inventaire (EF-59) : champ proposé au seul type daté, refus nommé sur le champ,
 * date relue dans la liste des lots. Le camp visé est déjà exploité : rien n'est écrit au journal.
 */
test.describe("VF-64 — date d'ouverture de l'inventaire repris", () => {
  test("la date n'est proposée que pour l'inventaire d'ouverture (EF-59)", async ({ page }) => {
    // Arrange
    await page.goto(VF64.chemin);
    await page.getByLabel(L.type).selectOption({ label: L.typeDenrees });
    await expect(page.getByLabel(L.date)).toHaveCount(0);

    // Act
    await page.getByLabel(L.type).selectOption({ label: L.typeOuverture });

    // Assert
    await expect(page.getByLabel(L.date)).toBeVisible();
    await controlerPage(page);
  });

  for (const [cas, message] of [["future", X.future], ["close", X.close]] as const) {
    test(`une date refusée (${cas}) est nommée sur son champ (EF-59)`, async ({ page }) => {
      // Act
      await deposer(page, VF64.dates[cas]);

      // Assert
      const carte = page.getByRole("region", { name: L.nouveauLot });
      await expect(carte.locator(".erreur-champ")).toContainText(message);
      await expect(page.getByLabel(L.date)).toHaveAttribute("aria-invalid", "true");
      await controlerPage(page);
    });
  }

  test("la date saisie est relue avec le lot (EF-59)", async ({ page }) => {
    // Arrange
    const jour = aujourdhui();

    // Act
    await deposer(page, jour);

    // Assert
    await expect(page.getByRole("region", { name: L.nouveauLot }).getByRole("status")).toContainText(X.verdict);
    await expect(page.getByRole("table").getByText(X.ouverture.replace("{}", jour)).first()).toBeVisible();
    await controlerPage(page);
  });
});
