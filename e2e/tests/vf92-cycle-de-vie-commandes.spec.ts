import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF92 } from "../src/donnees";

/**
 * VF-92 — cycle de vie des commandes : statut affiché et filtré dans la liste ; sur la commande envoyée, actions du cycle et modales de
 * l'avenant et de l'annulation contrôlées (axe-core, débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence. Rien
 * n'est enregistré : seuls des motifs vides, refusés avant l'envoi, sont soumis ; la commande de démonstration garde son état.
 */
test.describe("VF-92 — confirmation, avenant, annulation et renvoi des commandes", () => {
  test("la liste se filtre par statut et en montre la pastille (EF-36)", async ({ page }) => {
    // Arrange
    await page.goto(VF92.listeChemin);

    // Act
    await page.getByLabel(VF92.filtreEtat).selectOption(VF92.statutEnvoyee);

    // Assert
    const ligne = page.getByRole("table", { name: VF92.legendeListe }).getByRole("row", { name: new RegExp(VF92.envoyee) });
    await expect(ligne).toContainText(VF92.libelleEnvoyee);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la commande envoyée propose confirmation, avenant et annulation (EF-37)", async ({ page }) => {
    // Act
    await page.goto(`${VF92.listeChemin}/${VF92.envoyeeId}`);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF92.envoyee })).toBeVisible();
    await expect(page.getByRole("button", { name: VF92.confirmer })).toBeVisible();
    await expect(page.getByRole("button", { name: VF92.etablirAvenant })).toBeVisible();
    await expect(page.getByRole("button", { name: VF92.annuler })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("l'avenant sans motif est refusé avant l'envoi, dans une modale conforme (EF-37)", async ({ page }) => {
    // Arrange
    await page.goto(`${VF92.listeChemin}/${VF92.envoyeeId}`);
    await page.getByRole("button", { name: VF92.etablirAvenant }).click();
    const modale = page.getByRole("dialog", { name: VF92.titreAvenant });

    // Act
    await modale.getByRole("button", { name: VF92.etablir }).click();

    // Assert
    await expect(modale.getByText(VF92.erreurMotifAvenant)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });

  test("l'annulation sans motif est refusée avant l'envoi, dans une modale conforme (EF-36, EF-37)", async ({ page }) => {
    // Arrange
    await page.goto(`${VF92.listeChemin}/${VF92.envoyeeId}`);
    await page.getByRole("button", { name: VF92.annuler }).click();
    const modale = page.getByRole("dialog", { name: VF92.titreAnnulation });

    // Act
    await modale.getByRole("button", { name: VF92.annuler }).click();

    // Assert
    await expect(modale.getByText(VF92.erreurMotifAnnulation)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });
});
