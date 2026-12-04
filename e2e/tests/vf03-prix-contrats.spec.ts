import type { Locator, Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { dateDansJours, titreVf03, VF03 } from "../src/donnees";

const ECRAN = "/approvisionnement/prix";
const LISTE = `${ECRAN}/listes/${VF03.listeEnExamenId}`;
const CONTRAT = `${ECRAN}/contrats/${VF03.contratId}`;
const L = VF03.libelles;
const T = VF03.titres;

/** Contrôle la modale ouverte (axe-core, débordement, cibles, superposition), puis la referme sans enregistrer. */
async function controlerPuisFermer(page: Page, modale: Locator): Promise<void> {
  await expect(modale).toBeVisible();
  await verifierConformite(page);
  await verifierSansSuperposition(page, "dialog[open]");
  await modale.getByRole("button", { name: L.fermer }).click();
  await expect(modale).toBeHidden();
}

/** Contrôle la page entière : axe-core, débordement horizontal, cibles et superposition. */
async function controlerPage(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

/**
 * VF-03 — prix fournisseurs et contrats d'approvisionnement : chaque onglet, la liste en examen, la fiche du contrat et chaque
 * modale sont contrôlés à chaque largeur de référence (un projet Playwright par largeur). Rien n'est accepté ni rejeté : l'examen
 * effectif est couvert par les tests du client et du serveur, et le jeu de démonstration reste intact d'un tir à l'autre. Libellés
 * et données viennent de `donnees/vf03-prix-contrats.json`.
 */
test.describe("VF-03 — prix et contrats", () => {
  test("l'onglet des listes signale la quarantaine et propose l'examen de la liste suspecte (EF-09)", async ({ page }) => {
    // Act
    await page.goto(ECRAN);

    // Assert
    await expect(page.getByRole("tab", { name: VF03.onglets.listes })).toHaveAttribute("aria-selected", "true");
    await expect(page.getByRole("button", { name: L.examiner })).toBeVisible();
    await expect(page.getByRole("link", { name: L.examiner }).first()).toBeVisible();
    await controlerPage(page);
  });

  test("le bandeau ouvre l'onglet de quarantaine, qui liste la liste en examen (EF-09)", async ({ page }) => {
    // Arrange
    await page.goto(ECRAN);

    // Act
    await page.getByRole("button", { name: L.examiner }).click();

    // Assert
    await expect(page.getByRole("tab", { name: new RegExp(`^${VF03.onglets.quarantaine}`) })).toHaveAttribute("aria-selected", "true");
    await expect(page.locator(`a[href="${LISTE}"]`)).toBeVisible();
    await controlerPage(page);
  });

  test("un fichier dont une ligne cite un article inconnu est rejeté, rapport annoncé (EF-09)", async ({ page }) => {
    // Arrange
    await page.goto(ECRAN);
    await page.getByLabel(L.fournisseur).selectOption({ label: VF03.fournisseur });
    await page.getByLabel(L.enVigueurLe).fill(dateDansJours(VF03.joursAvantVigueur));
    await page.getByLabel(L.fichier).setInputFiles({ name: VF03.fichierRejete.nom, mimeType: "text/csv",
      buffer: Buffer.from(VF03.fichierRejete.contenu, "utf8") });

    // Act
    await page.getByRole("button", { name: L.charger }).click();

    // Assert
    const rapport = page.getByRole("status").filter({ hasText: VF03.textes.listeRejetee });
    await expect(rapport).toBeVisible();
    await rapport.getByRole("link").click();
    await expect(page.getByText(VF03.textes.articleInconnu)).toBeVisible();
    await controlerPage(page);
  });

  test("la modale du seuil de variation est conforme (EF-09)", async ({ page }) => {
    // Arrange
    await page.goto(ECRAN);

    // Act
    await page.getByRole("button", { name: L.modifierSeuil }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: T.seuil });
    await expect(modale.getByLabel(L.seuil)).toBeVisible();
    await controlerPuisFermer(page, modale);
  });

  test("l'onglet des contrats et la modale « Nouveau contrat » sont conformes (EF-43)", async ({ page }) => {
    // Arrange
    await page.goto(ECRAN);
    await page.getByRole("tab", { name: VF03.onglets.contrats }).click();
    await expect(page.getByRole("link", { name: VF03.numeroContrat })).toBeVisible();
    await controlerPage(page);

    // Act
    await page.getByRole("button", { name: L.nouveauContrat }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: L.nouveauContrat });
    await expect(modale.getByRole("group", { name: L.sitesDesservis })).toBeVisible();
    await controlerPuisFermer(page, modale);
  });

  test("la liste en examen écrit la variation signée et filtre par statut (EF-09)", async ({ page }) => {
    // Arrange
    await page.goto(LISTE);
    const ligne = page.getByRole("row").filter({ hasText: VF03.codeSuspect });
    await expect(ligne).toContainText(VF03.variationSuspecte);

    // Act
    await page.getByLabel(L.filtreStatut).selectOption({ label: L.enQuarantaine });

    // Assert
    await expect(page.getByRole("button", { name: titreVf03(T.accepterLigne, VF03.ligneSuspecte) })).toBeVisible();
    await expect(page.getByRole("row")).toHaveCount(2);
    await controlerPage(page);
  });

  test("la modale de rejet exige un motif et nomme le champ (EF-09)", async ({ page }) => {
    // Arrange
    await page.goto(LISTE);
    await page.getByRole("button", { name: titreVf03(T.rejeterLigne, VF03.ligneSuspecte) }).click();
    const modale = page.getByRole("dialog", { name: new RegExp(`^${titreVf03(T.rejeterLigne, VF03.ligneSuspecte)} `) });

    // Act
    await modale.getByRole("button", { name: L.confirmerRejet }).click();

    // Assert
    await expect(modale.getByText(VF03.textes.motifInvalide)).toBeVisible();
    await expect(modale.getByLabel(L.motif)).toHaveAttribute("aria-invalid", "true");
    await controlerPuisFermer(page, modale);
  });

  test("la fiche du contrat et la modale du prix convenu sont conformes (EF-43)", async ({ page }) => {
    // Arrange
    await page.goto(CONTRAT);
    await expect(page.getByRole("heading", { level: 1 })).toContainText(VF03.numeroContrat);
    await controlerPage(page);

    // Act
    await page.getByRole("button", { name: L.nouveauPrixConvenu }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: titreVf03(T.prixConvenu, VF03.numeroContrat) });
    await expect(modale.getByLabel(L.prixConvenu)).toBeVisible();
    await controlerPuisFermer(page, modale);
  });
});
