import type { Locator, Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF08 } from "../src/donnees";

/** Commande « Modifier » de la règle d'équilibre de coût du jeu de démonstration, quel que soit son rang au tableau. */
function modifierRegle(page: Page): Locator {
  return page.getByRole("button", { name: new RegExp(`^Modifier la règle \\d+ : ${VF08.regleModifiee}$`) });
}

/**
 * VF-08 — menus d'un cycle, règles de composition et validation : la grille, les contrôles, le coût prévisionnel et chaque modale
 * sont contrôlés (axe-core, débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est enregistré : le
 * jeu de démonstration suffit : le cycle d'hiver reste en brouillon, les cycles de printemps (en validation), d'été (approuvé)
 * et d'automne (retourné) gardent leur état d'un tir à l'autre ; une écriture refusée ou simulée ne change rien.
 */
test.describe("VF-08 — menus, règles de composition et validation", () => {
  test("la grille du cycle publie les contrôles et le coût prévisionnel (EF-18, EF-20, EF-27)", async ({ page }) => {
    // Act
    await page.goto(`/planification/cycles/${VF08.cycleId}`);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF08.cycle })).toBeVisible();
    await expect(page.getByRole("region", { name: VF08.controlesTitre }).getByRole("button", { name: VF08.aller })).toBeVisible();
    await expect(page.getByRole("region", { name: VF08.coutTitre })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("« Aller » d'un contrôle place le focus sur le repas en cause (EF-20)", async ({ page }) => {
    // Arrange
    await page.goto(`/planification/cycles/${VF08.cycleId}`);

    // Act
    await page.getByRole("button", { name: VF08.aller }).click();

    // Assert
    await expect(page.locator(`[id^="${VF08.cellule}"]:focus`)).toHaveCount(1);
  });

  test("la modale de choix du repas est conforme (EF-18)", async ({ page }) => {
    // Arrange
    await page.goto(`/planification/cycles/${VF08.cycleId}`);

    // Act
    await page.getByRole("button", { name: VF08.composer }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: VF08.titreChoix });
    await expect(modale.getByText(VF08.metsDuChoix).first()).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la modale de l'historique des modifications est conforme (EF-27)", async ({ page }) => {
    // Arrange
    await page.goto(`/planification/cycles/${VF08.cycleId}`);

    // Act
    await page.getByRole("button", { name: VF08.historique }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF08.titreHistorique })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la modale d'ajout d'une règle de composition est conforme (EF-20, EF-21, EF-22)", async ({ page }) => {
    // Arrange
    await page.goto(VF08.reglesChemin);

    // Act
    await page.getByRole("button", { name: VF08.ajouterRegle }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF08.titreAjoutRegle })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la modale des familles d'un mets est conforme (EF-20)", async ({ page }) => {
    // Arrange
    await page.goto(VF08.reglesChemin);

    // Act
    await page.getByRole("button", { name: VF08.classerMets }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF08.titreFamilles })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la modale de modification d'une règle de composition est conforme (EF-22)", async ({ page }) => {
    // Arrange
    await page.goto(VF08.reglesChemin);

    // Act
    await modifierRegle(page).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF08.titreModificationRegle })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("une modification concurrente de la règle est annoncée dans la modale, sans rien écrire (EF-22)", async ({ page }) => {
    // Arrange
    await page.route("**/api/v1/menu/regles/*", (route) => route.request().method() === "PUT"
      ? route.fulfill({ status: 409, contentType: "application/problem+json", body: JSON.stringify({ status: 409,
        code: "commun.conflit.modification-concurrente", auteur: VF08.conflitAuteur, modifieLe: "2026-12-04T15:30:00Z" }) })
      : route.fallback());
    await page.goto(VF08.reglesChemin);
    await modifierRegle(page).click();
    const modale = page.getByRole("dialog", { name: VF08.titreModificationRegle });

    // Act
    await modale.getByRole("button", { name: VF08.enregistrerRegle }).click();

    // Assert
    await expect(modale.getByText(VF08.conflitTitre)).toBeVisible();
    await expect(modale).toContainText(VF08.conflitAuteur);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("un cycle en validation, soumis par une autre personne, offre l'approbation et le retour (EF-21)", async ({ page }) => {
    // Act
    await page.goto(`/planification/cycles/${VF08.cycleEnValidationId}`);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF08.cycleEnValidation })).toBeVisible();
    await expect(page.getByText(VF08.etatEnValidation, { exact: true })).toBeVisible();
    await expect(page.getByRole("button", { name: VF08.approuver })).toBeVisible();
    await expect(page.getByRole("button", { name: VF08.retourner })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la modale « Retourner avec commentaires » est conforme (EF-21)", async ({ page }) => {
    // Arrange
    await page.goto(`/planification/cycles/${VF08.cycleEnValidationId}`);

    // Act
    await page.getByRole("button", { name: VF08.retourner }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF08.titreRetour })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("un retour sans commentaire est refusé en nommant le champ, sans rien écrire (EF-21)", async ({ page }) => {
    // Arrange
    await page.goto(`/planification/cycles/${VF08.cycleEnValidationId}`);
    await page.getByRole("button", { name: VF08.retourner }).click();
    const modale = page.getByRole("dialog", { name: VF08.titreRetour });

    // Act
    await modale.getByRole("button", { name: VF08.envoyerRetour }).click();

    // Assert
    await expect(modale.getByText(VF08.commentaireInvalide).first()).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("un cycle approuvé se lit sans commande d'écriture ni de décision (EF-21)", async ({ page }) => {
    // Act
    await page.goto(`/planification/cycles/${VF08.cycleApprouveId}`);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF08.cycleApprouve })).toBeVisible();
    await expect(page.getByText(VF08.etatApprouve, { exact: true })).toBeVisible();
    await expect(page.getByRole("button", { name: VF08.approuver })).toHaveCount(0);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("un cycle retourné affiche le commentaire de la gestion de contrats (EF-21)", async ({ page }) => {
    // Act
    await page.goto(`/planification/cycles/${VF08.cycleRetourneId}`);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF08.cycleRetourne })).toBeVisible();
    await expect(page.getByText(VF08.etatRetourne, { exact: true })).toBeVisible();
    await expect(page.getByText(VF08.commentaireRetour)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
