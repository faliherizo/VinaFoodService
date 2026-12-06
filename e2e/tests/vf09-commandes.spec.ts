import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF09 } from "../src/donnees";

/**
 * VF-09 — commandes aux fournisseurs : la liste, la commande dans chacun de ses états et chaque modale sont contrôlées (axe-core,
 * débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est enregistré : les commandes de
 * démonstration gardent leur état d'un tir à l'autre ; seules des saisies refusées sont envoyées.
 */
test.describe("VF-09 — commandes, validation et bon de commande", () => {
  test("la liste des commandes est conforme et mène à chaque commande (EF-36)", async ({ page }) => {
    // Act
    await page.goto(VF09.listeChemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF09.titreListe })).toBeVisible();
    const tableau = page.getByRole("table", { name: VF09.legendeListe });
    await expect(tableau.getByRole("link", { name: VF09.brouillon })).toBeVisible();
    await expect(tableau.getByRole("link", { name: VF09.envoyee })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la préparation incomplète dit quoi corriger, dans une modale conforme (EF-36)", async ({ page }) => {
    // Arrange
    await page.goto(VF09.listeChemin);
    await page.getByRole("button", { name: VF09.preparer }).click();
    const modale = page.getByRole("dialog", { name: VF09.titrePreparation });

    // Act
    await modale.getByRole("button", { name: VF09.envoyerPreparation }).click();

    // Assert
    await expect(modale.getByText(VF09.erreurSite)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("le brouillon publie la formule et refuse une quantité hors règles avant l'envoi (EF-36)", async ({ page }) => {
    // Arrange
    await page.goto(`${VF09.listeChemin}/${VF09.brouillonId}`);
    const champ = page.getByLabel(VF09.champQuantite);

    // Act
    await champ.fill(VF09.quantiteInvalide);
    await page.getByRole("button", { name: VF09.enregistrerQuantite }).click();

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF09.brouillon })).toBeVisible();
    await expect(page.getByText(VF09.formule)).toBeVisible();
    await expect(page.getByText(VF09.erreurQuantite)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la commande à valider propose la décision ; le retour sans commentaire est refusé (EF-37)", async ({ page }) => {
    // Arrange
    await page.goto(`${VF09.listeChemin}/${VF09.aValiderId}`);
    await expect(page.getByRole("button", { name: VF09.valider })).toBeVisible();
    await page.getByRole("button", { name: VF09.retourner }).click();
    const modale = page.getByRole("dialog", { name: VF09.titreRetour });

    // Act
    await modale.getByRole("button", { name: VF09.retourner }).click();

    // Assert
    await expect(modale.getByText(VF09.commentaireInvalide)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("la commande envoyée rend son bon de commande en PDF (EF-37)", async ({ page }) => {
    // Arrange
    await page.goto(`${VF09.listeChemin}/${VF09.envoyeeId}`);
    const telechargement = page.waitForEvent("download");

    // Act
    await page.getByRole("button", { name: VF09.bon }).click();

    // Assert
    expect((await telechargement).suggestedFilename()).toBe(VF09.fichierBon);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la modale du canal d'envoi est conforme et montre le courriel du fournisseur (EF-37)", async ({ page }) => {
    // Arrange
    await page.goto(`${VF09.listeChemin}/${VF09.envoyeeId}`);

    // Act
    await page.getByRole("button", { name: VF09.regler }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF09.titreCanal }).getByRole("textbox")).toHaveValue(VF09.courrielCanal);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });
});
