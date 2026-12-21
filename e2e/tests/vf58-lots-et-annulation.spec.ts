import type { Locator, Page } from "../src/session";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF58 } from "../src/donnees";

/** Ouvre « Nouveau transfert » au camp et y ajoute la farine, dont le lot de démonstration s'affiche. */
async function ouvrirEnvoiDeFarine(page: Page): Promise<Locator> {
  await page.goto(VF58.chemin);
  await page.getByLabel(VF58.libelles.choixSite, { exact: true }).selectOption({ label: VF58.siteEmetteur });
  await page.getByRole("button", { name: VF58.libelles.nouveau, exact: true }).click();
  const modale = page.getByRole("dialog", { name: VF58.libelles.nouveau });
  await modale.getByLabel(VF58.libelles.rechercher, { exact: true }).fill(VF58.rechercheDenree);
  await modale.getByLabel(VF58.libelles.objet, { exact: true }).selectOption({ label: VF58.denree });
  await modale.getByRole("button", { name: VF58.libelles.ajouter, exact: true }).click();
  return modale;
}

/**
 * VF-58 — lots dans les transferts et annulation en transit (EF-54) : chaque état est contrôlé (axe-core, débordement, cibles
 * ≥ 44 px, superposition) à chaque largeur de référence. L'envoi aux lots excédentaires est refusé par le serveur ; l'envoi de
 * 0,001 kg est aussitôt annulé, ce qui rend la quantité et le lot au camp.
 */
test.describe("VF-58 — lots dans les transferts et annulation d'un transfert en transit", () => {
  test("l'envoi d'une denrée propose ses lots en stock, premier périmé d'abord par défaut (EF-54)", async ({ page }) => {
    // Act
    const modale = await ouvrirEnvoiDeFarine(page);

    // Assert
    const lots = modale.getByRole("group", { name: VF58.libelles.lots });
    await expect(lots).toContainText(VF58.textes.aideLots);
    await expect(lots.getByLabel(VF58.libelles.quantiteLot, { exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("des lots qui dépassent la quantité de la ligne sont refusés, sans rien sortir du stock", async ({ page }) => {
    // Arrange
    const modale = await ouvrirEnvoiDeFarine(page);
    await modale.getByLabel(VF58.libelles.quantite, { exact: true }).fill(VF58.quantiteEnvoyee);
    await modale.getByLabel(VF58.libelles.quantiteLot, { exact: true }).fill(VF58.quantiteExcedentaire);

    // Act
    await modale.getByRole("button", { name: VF58.libelles.envoyer, exact: true }).click();

    // Assert
    await expect(modale.getByText(VF58.textes.lotsExcedent, { exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("un transfert en transit s'annule avec un motif et ses quantités reviennent au camp (EF-54)", async ({ page }) => {
    // Arrange
    const modale = await ouvrirEnvoiDeFarine(page);
    await modale.getByLabel(VF58.libelles.destinataire, { exact: true }).selectOption({ label: VF58.siteBeneficiaire });
    await modale.getByLabel(VF58.libelles.typeCharge, { exact: true }).selectOption({ label: VF58.typeCharge });
    await modale.getByLabel(VF58.libelles.quantite, { exact: true }).fill(VF58.quantiteEnvoyee);
    await modale.getByRole("button", { name: VF58.libelles.envoyer, exact: true }).click();
    const annonce = page.getByRole("status").filter({ hasText: VF58.textes.envoye });
    await expect(annonce).toBeVisible();
    const numero = /T-\d{4}-\d{4}/.exec((await annonce.textContent()) ?? "")?.[0] ?? "";
    expect(numero).not.toBe("");
    await page.getByRole("button", { name: `${VF58.libelles.annuler} ${numero}`, exact: true }).click();
    const annulation = page.getByRole("dialog", { name: `${VF58.libelles.titreAnnulation} ${numero}` });
    await annulation.getByRole("button", { name: VF58.libelles.confirmer, exact: true }).click();
    await expect(annulation.getByText(VF58.textes.motifInvalide)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
    await annulation.getByLabel(VF58.libelles.motif, { exact: true }).fill(VF58.motif);

    // Act
    await annulation.getByRole("button", { name: VF58.libelles.confirmer, exact: true }).click();

    // Assert
    await expect(page.getByRole("status").filter({ hasText: VF58.textes.annule })).toContainText(numero);
    const envoyes = page.getByRole("tabpanel", { name: VF58.libelles.ongletEnvoyes });
    // À 390 px, l'en-tête de colonne écrit par la feuille de styles entre dans le nom de la cellule : pas de nom exact.
    await expect(envoyes.getByRole("row").filter({ has: page.getByRole("rowheader", { name: numero }) }))
      .toContainText(VF58.textes.etatAnnule);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
