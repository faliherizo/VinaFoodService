import type { Locator, Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF20 } from "../src/donnees";

function carte(page: Page): Locator {
  return page.getByRole("region", { name: VF20.titreCarte, exact: true });
}

function nomme(gabarit: string, nom: string): string {
  return gabarit.replace("{}", nom);
}

async function choisirLeCycle(page: Page): Promise<Locator> {
  await page.goto(VF20.chemin);
  const simulation = carte(page);
  await simulation.getByLabel(VF20.champCycle, { exact: true }).selectOption(VF20.cycleId);
  return simulation;
}

/**
 * VF-20 — simulation de scénarios (EF-28, ADR 0151) sur le cycle d'hiver du camp de démonstration (menu/demo-005) : résultats et
 * facteurs, erreur de champ, comparaison des deux scénarios enregistrés, confirmation de l'application ouverte puis fermée. Rien
 * n'est enregistré ni appliqué : le jeu reste intact d'un tir à l'autre. Chaque état est contrôlé (axe-core, débordement, cibles
 * ≥ 44 px, superposition) à chaque largeur de référence.
 */
test.describe("VF-20 — simulation de scénarios", () => {
  test("une variation des présences est simulée sans rien écrire : écart et facteurs publiés (EF-28, ADR 0104)", async ({ page }) => {
    // Arrange
    const simulation = await choisirLeCycle(page);
    await simulation.getByLabel(VF20.champPremierJour, { exact: true }).fill(VF20.premierJour);
    await simulation.getByRole("button", { name: VF20.ajouterVariation }).click();
    await simulation.getByLabel(VF20.champPresences, { exact: true }).fill(VF20.presences);

    // Act
    await simulation.getByRole("button", { name: VF20.lancer }).click();

    // Assert
    await expect(simulation.getByText(VF20.calculee)).toBeVisible();
    await expect(simulation.getByRole("table", { name: VF20.resultats })).toBeVisible();
    await expect(simulation.getByRole("heading", { name: VF20.facteurs })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une variation incomplète nomme le champ à corriger, et reste conforme", async ({ page }) => {
    // Arrange
    const simulation = await choisirLeCycle(page);
    await simulation.getByRole("button", { name: VF20.ajouterVariation }).click();

    // Act
    await simulation.getByRole("button", { name: VF20.lancer }).click();

    // Assert
    await expect(simulation.getByText(VF20.champExige)).toBeVisible();
    await expect(simulation.getByLabel(VF20.champPresences, { exact: true })).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("les deux scénarios enregistrés se comparent côte à côte (EF-28)", async ({ page }) => {
    // Arrange
    const simulation = await choisirLeCycle(page);
    await simulation.getByRole("checkbox", { name: nomme(VF20.comparer, VF20.scenarioPresences) }).check();
    await simulation.getByRole("checkbox", { name: nomme(VF20.comparer, VF20.scenarioRemplacement) }).check();

    // Act
    await simulation.getByRole("button", { name: VF20.comparerSelection }).click();

    // Assert
    await expect(simulation.getByRole("table", { name: new RegExp(`^${VF20.comparaison}`) })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la confirmation de l'application s'ouvre conforme et se ferme sans rien appliquer (ADR 0151)", async ({ page }) => {
    // Arrange
    const simulation = await choisirLeCycle(page);
    await simulation.getByRole("button", { name: nomme(VF20.relire, VF20.scenarioRemplacement) }).click();
    const commande = simulation.getByRole("button", { name: nomme(VF20.appliquer, VF20.scenarioRemplacement) });

    // Act
    await commande.click();

    // Assert
    await expect(page.getByRole("dialog")).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
    await page.keyboard.press("Escape");
    await expect(page.getByRole("dialog")).toBeHidden();
    await expect(commande).toBeFocused();
  });
});
