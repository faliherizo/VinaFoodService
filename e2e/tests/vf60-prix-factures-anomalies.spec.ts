import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF60 } from "../src/donnees";

/**
 * VF-60 — prix facturé hors du prix convenu (EF-63, maquette 24) : le contrôle se règle par une tolérance en pourcentage et une
 * tolérance en montant de la ligne, bornées ; un montant hors bornes est refusé et relié à son champ ; la liste des anomalies se filtre
 * par ce type. Rien n'est enregistré, aucune facture n'est saisie : les paramètres et les budgets du tenant restent intacts d'un tir à
 * l'autre. Chaque état est contrôlé (axe-core, débordement, cibles, superposition) à chaque largeur de référence.
 */
test.describe("VF-60 — prix facturé hors du prix convenu", () => {
  test("le contrôle se règle en pourcentage puis en montant de la ligne, bornes affichées", async ({ page }) => {
    // Act
    await page.goto(VF60.cheminSeuils);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF60.titreSeuils })).toBeVisible();
    const controle = page.getByRole("group", { name: VF60.controle });
    await expect(controle.getByLabel(VF60.tolerancePourcentage)).toBeVisible();
    await expect(controle.getByLabel(VF60.toleranceMontant)).toBeVisible();
    await expect(controle.getByText(VF60.bornesMontant)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("un montant hors bornes est refusé et relié à son champ", async ({ page }) => {
    // Arrange
    await page.goto(VF60.cheminSeuils);
    const controle = page.getByRole("group", { name: VF60.controle });
    const montant = controle.getByLabel(VF60.toleranceMontant);
    await montant.fill(VF60.montantHorsBornes);

    // Act
    await page.getByRole("button", { name: VF60.enregistrer }).click();

    // Assert
    await expect(controle.getByText(VF60.erreurMontant)).toBeVisible();
    await expect(montant).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la liste des anomalies se filtre par le prix facturé et garde le filtre dans l'adresse", async ({ page }) => {
    // Arrange
    await page.goto(VF60.cheminAnomalies);
    await expect(page.getByRole("heading", { level: 1, name: VF60.titreAnomalies })).toBeVisible();

    // Act
    await page.getByRole("combobox", { name: VF60.filtreType }).selectOption({ label: VF60.type });

    // Assert
    await expect(page).toHaveURL(/type=PRIX_FACTURE_HORS_CONVENU/);
    await expect(page.getByRole("combobox", { name: VF60.filtreType })).toHaveValue("PRIX_FACTURE_HORS_CONVENU");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
