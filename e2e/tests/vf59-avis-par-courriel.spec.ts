import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF59 } from "../src/donnees";

/**
 * VF-59 — avis d'alertes par courriel consenti (EF-47, ENF-05, ADR 0186). La section « Avis par courriel » de la liste des alertes
 * propose le courriel à l'adresse du compte, seulement après un consentement explicite (case décochée par défaut, finalité liée) ; un
 * compte sans adresse connue n'y voit qu'une explication. Le plafond quotidien du tenant se règle dans les paramètres des alertes, de 1
 * à 24. Chaque état est contrôlé (axe-core, débordement, cibles, superposition) à chaque largeur de référence ; rien n'est enregistré :
 * les deux saisies sont refusées côté client.
 */
test.describe("VF-59 — avis d'alertes par courriel", () => {
  test("la section du courriel exige le consentement avant tout envoi", async ({ page }) => {
    // Arrange
    await page.goto(VF59.chemin);
    const section = page.getByRole("region", { name: VF59.section, exact: true });
    await expect(section).toBeVisible();
    const sansAdresse = section.getByText(VF59.sansAdresse);
    test.skip(await sansAdresse.isVisible(), "compte de la session sans adresse courriel : seule l'explication est rendue");
    const consentement = section.getByRole("checkbox", { name: VF59.consentement, exact: true });
    await expect(consentement).not.toBeChecked();

    // Act
    await section.getByRole("button", { name: VF59.activer, exact: true }).click();

    // Assert
    await expect(section.getByText(VF59.consentementRequis)).toBeVisible();
    await expect(consentement).toHaveAttribute("aria-invalid", "true");
    await expect(section.getByRole("combobox", { name: VF59.langue, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le plafond du tenant refuse une valeur hors bornes", async ({ page }) => {
    // Arrange
    await page.goto(VF59.cheminParametres);
    const section = page.getByRole("region", { name: VF59.sectionPlafond, exact: true });
    const plafond = section.getByRole("spinbutton", { name: VF59.plafond, exact: true });
    await plafond.fill(VF59.plafondTropGrand);

    // Act
    await section.getByRole("button", { name: VF59.enregistrerPlafond, exact: true }).click();

    // Assert
    await expect(section.getByText(VF59.plafondHorsBornes)).toBeVisible();
    await expect(plafond).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
