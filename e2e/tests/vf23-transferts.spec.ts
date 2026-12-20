import type { Page } from "../src/session";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF23 } from "../src/donnees";

async function choisirSite(page: Page, site: string): Promise<void> {
  await page.getByLabel(VF23.libelles.choixSite, { exact: true }).selectOption({ label: site });
}

/**
 * VF-23 — transactions intersites (EF-54) : chaque état de l'écran et de ses modales est contrôlé (axe-core, débordement, cibles
 * ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est enregistré : l'envoi incomplet et le refus sans motif sont
 * refusés par le serveur, et le seuil n'est pas remplacé ; le jeu de démonstration reste intact d'un tir à l'autre.
 */
test.describe("VF-23 — transactions intersites : transferts, production centralisée, charges internes", () => {
  test("l'écran invite à choisir un site et annonce le seuil d'approbation du tenant (EF-54)", async ({ page }) => {
    // Act
    await page.goto(VF23.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF23.libelles.titre })).toBeVisible();
    await expect(page.getByText(VF23.textes.invitation)).toBeVisible();
    await expect(page.getByRole("note")).toContainText(VF23.textes.bandeau);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le site émetteur liste ses transferts envoyés, dont la production à approuver (EF-54)", async ({ page }) => {
    // Arrange
    await page.goto(VF23.chemin);

    // Act
    await choisirSite(page, VF23.siteEmetteur);

    // Assert
    const envoyes = page.getByRole("tabpanel", { name: VF23.libelles.ongletEnvoyes });
    await expect(envoyes.getByRole("row", { name: new RegExp(VF23.transfertRecu) })).toContainText(VF23.textes.recu);
    await expect(envoyes.getByRole("row", { name: new RegExp(VF23.transfertAApprouver) })).toContainText(VF23.textes.aApprouver);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le site bénéficiaire voit le transfert reçu et sa charge interne (EF-54)", async ({ page }) => {
    // Arrange
    await page.goto(VF23.chemin);
    await choisirSite(page, VF23.siteBeneficiaire);

    // Act
    await page.getByRole("tab", { name: VF23.libelles.ongletRecus }).click();

    // Assert
    const recus = page.getByRole("tabpanel", { name: VF23.libelles.ongletRecus });
    await expect(recus.getByRole("row", { name: new RegExp(VF23.transfertRecu) })).toContainText(VF23.textes.recu);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("un envoi incomplet nomme chaque champ à corriger, sans rien sortir du stock", async ({ page }) => {
    // Arrange
    await page.goto(VF23.chemin);
    await choisirSite(page, VF23.siteEmetteur);
    await page.getByRole("button", { name: VF23.libelles.nouveau }).click();
    const modale = page.getByRole("dialog", { name: VF23.libelles.nouveau });
    await modale.getByLabel(VF23.libelles.rechercher).fill(VF23.rechercheDenree);
    await modale.getByLabel(VF23.libelles.objet, { exact: true }).selectOption({ label: VF23.denree });
    await modale.getByRole("button", { name: VF23.libelles.ajouter }).click();
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: VF23.libelles.envoyer }).click();

    // Assert
    await expect(modale.getByText(VF23.textes.destinataireInvalide)).toBeVisible();
    await expect(modale.getByText(VF23.textes.typeInvalide)).toBeVisible();
    await expect(modale.getByText(VF23.textes.quantiteInvalide)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("refuser un transfert à approuver exige un motif (séparation des tâches)", async ({ page }) => {
    // Arrange
    await page.goto(VF23.chemin);
    await choisirSite(page, VF23.siteEmetteur);
    await page.getByRole("tab", { name: new RegExp(VF23.libelles.ongletAApprouver) }).click();
    await page.getByRole("button", { name: VF23.libelles.decider }).click();
    const modale = page.getByRole("dialog", { name: VF23.libelles.titreDecision });
    await expect(modale.getByRole("button", { name: VF23.libelles.refuser })).toBeVisible();
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: VF23.libelles.refuser }).click();

    // Assert
    await expect(modale.getByText(VF23.textes.motifInvalide)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("le seuil d'approbation se lit dans sa modale, sans être remplacé", async ({ page }) => {
    // Arrange
    await page.goto(VF23.chemin);

    // Act
    await page.getByRole("button", { name: VF23.libelles.seuil }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: VF23.libelles.titreSeuil });
    await expect(modale.getByRole("textbox")).not.toHaveValue("");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
    await modale.getByRole("button", { name: VF23.libelles.fermer }).click();
    await expect(modale).toBeHidden();
  });
});
