import type { Locator, Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF19 } from "../src/donnees";

function cheminPropositions(strategie: string): string {
  return `${VF19.chemin}?cycle=${VF19.cycleId}&strategie=${strategie}`;
}

/** Première carte de proposition : section titrée « Jour n (date), repas : … ». */
function premiereProposition(page: Page): Locator {
  return page.getByRole("region", { name: VF19.titreSection })
    .getByRole("region", { name: new RegExp(`^${VF19.debutProposition}\\d+`) }).first();
}

/**
 * VF-19 — recommandations expliquées (EF-26, EF-48, EF-49, ADR 0104) : la carte des propositions, la modale de refus (erreur de
 * champ affichée) et la colonne « Réemploi proposé » du registre des surplus sont contrôlées (axe-core, débordement, cibles ≥ 44 px,
 * superposition) à chaque largeur de référence. Rien n'est décidé : le cycle de démonstration reste intact d'un tir à l'autre.
 */
test.describe("VF-19 — recommandations expliquées", () => {
  test("le choix du cycle place la demande dans l'adresse (EF-26)", async ({ page }) => {
    // Arrange
    await page.goto(VF19.chemin);
    await page.getByLabel(VF19.champCycle, { exact: true }).selectOption(VF19.cycleId);

    // Act
    await page.getByRole("button", { name: VF19.afficher }).click();

    // Assert
    await expect(page).toHaveURL(new RegExp(`cycle=${VF19.cycleId}`));
    await expect(page.getByLabel(VF19.champCycle, { exact: true }).locator("option:checked")).toContainText(VF19.cycle);
  });

  test("chaque proposition publie ce qui change et ses facteurs, avec « Accepter » et « Refuser » nommés (EF-49, ADR 0104)",
    async ({ page }) => {
      // Act
      await page.goto(cheminPropositions(VF19.strategie));

      // Assert
      const carte = premiereProposition(page);
      await expect(carte.getByRole("heading", { name: VF19.facteurs, exact: true })).toBeVisible();
      await expect(carte.getByRole("listitem").first()).toBeVisible();
      await expect(carte.getByRole("button", { name: new RegExp(`^${VF19.refuser}${VF19.debutProposition}`) })).toBeVisible();
      await expect(page.getByRole("region", { name: VF19.decisions })).toBeVisible();
      await verifierConformite(page);
      await verifierSansSuperposition(page, "main");
    });

  test("la modale de refus exige un motif et reste conforme, erreur affichée (ADR 0104)", async ({ page }) => {
    // Arrange
    await page.goto(cheminPropositions(VF19.strategie));
    await premiereProposition(page).getByRole("button", { name: new RegExp(`^${VF19.refuser}`) }).click();
    const modale = page.getByRole("dialog", { name: new RegExp(`^${VF19.refuser}`) });

    // Act
    await modale.getByRole("button", { name: VF19.refuserProposition }).click();

    // Assert
    await expect(modale.getByText(VF19.motifRequis)).toBeVisible();
    await expect(modale.getByLabel(VF19.motif)).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("le réemploi des surplus est proposé ou expliqué, et reste conforme (EF-48)", async ({ page }) => {
    // Act
    await page.goto(cheminPropositions(VF19.strategieReemploi));

    // Assert
    await expect(page.getByRole("region", { name: VF19.titreSection }).getByRole("region", { name: VF19.decisions })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le registre des surplus lit le réemploi proposé par le menu (EF-48)", async ({ page }) => {
    // Act
    await page.goto(VF19.cheminSurplus);

    // Assert
    const tableau = page.getByRole("table", { name: VF19.surplusDisponibles });
    await expect(tableau.getByRole("row").nth(1).getByRole("cell").last()).toHaveText(new RegExp(VF19.reemploi));
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
