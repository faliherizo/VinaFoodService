import { expect, test } from "../src/session";
import { allerJusqua } from "../src/listes";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF22 } from "../src/donnees";

/**
 * Ligne du site : à 390 px, chaque cellule écrit d'abord son en-tête de colonne (data-libelle), qui entre dans le nom de la ligne ;
 * le nom du site n'y est donc plus en tête.
 */
const LIGNE_SITE = new RegExp(VF22.site.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"));

const STATUT = new RegExp(VF22.textes.statuts);

/**
 * VF-22 — budgets par site et prestataire, engagements, comptes à payer et débours (EF-51 à EF-53) : chaque état de l'écran et de
 * ses modales est contrôlé (axe-core, débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence. Les assertions ne
 * dépendent d'aucun montant exact. Rien n'est enregistré : le débours sans montant est refusé par le serveur et les seuils ne sont pas
 * remplacés ; le jeu de démonstration reste intact d'un tir à l'autre.
 */
test.describe("VF-22 — budgets et information financière", () => {
  test("l'exercice présente ses indicateurs et chaque site avec un écart écrit (EF-51, EF-53)", async ({ page }) => {
    // Act
    await page.goto(VF22.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF22.libelles.titre })).toBeVisible();
    await expect(page.getByRole("list", { name: VF22.libelles.indicateurs })).toBeVisible();
    const sites = page.getByRole("tabpanel", { name: VF22.libelles.ongletSites });
    await expect(sites.getByRole("row", { name: LIGNE_SITE })).toContainText(STATUT);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le prévisionnel bascule entre graphique et tableau (EF-52)", async ({ page }) => {
    // Arrange — le prévisionnel de « tous les sites » est refusé au-delà de 20 sites (PrevisionnelTropVaste), que les sites créés par
    // d'autres specs dépassent : il est lu pour le camp de démonstration (VF-57).
    await page.goto(VF22.cheminPrevisionnel);
    const bascule = page.getByRole("button", { name: VF22.libelles.afficherTableau });
    const avant = await bascule.getAttribute("aria-pressed");

    // Act
    await bascule.click();

    // Assert
    await expect(bascule).toHaveAttribute("aria-pressed", avant === "true" ? "false" : "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("l'onglet des budgets ouvre le budget approuvé du camp (EF-51)", async ({ page }) => {
    // Arrange
    await page.goto(VF22.chemin);
    await page.getByRole("tab", { name: VF22.libelles.ongletBudgets }).click();
    const budgets = page.getByRole("tabpanel", { name: VF22.libelles.ongletBudgets });
    await expect(budgets.getByRole("row", { name: LIGNE_SITE })).toContainText(VF22.textes.approuve);
    await verifierConformite(page);

    // Act
    await budgets.getByRole("button", { name: VF22.libelles.ouvrirBudget }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: VF22.libelles.titreBudget });
    await expect(modale).toContainText(VF22.textes.approuve);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("un débours sans montant est refusé, rien n'est enregistré (EF-53)", async ({ page }) => {
    // Arrange
    await page.goto(VF22.chemin);
    await page.getByRole("tab", { name: VF22.libelles.ongletComptes }).click();
    await page.getByRole("tabpanel", { name: VF22.libelles.ongletComptes }).getByRole("button", { name: VF22.libelles.debourser }).click();
    const modale = page.getByRole("dialog", { name: VF22.libelles.titreDebours });
    await modale.getByLabel(VF22.libelles.montantDebours).fill("");
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: VF22.libelles.enregistrerDebours }).click();

    // Assert
    await expect(modale.getByText(VF22.textes.montantInvalide)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("le journal liste les écritures de la facture de démonstration (EF-53)", async ({ page }) => {
    // Arrange
    await page.goto(VF22.chemin);

    // Act
    await page.getByRole("tab", { name: VF22.libelles.ongletJournal }).click();

    // Assert
    const journal = page.getByRole("tabpanel", { name: VF22.libelles.ongletJournal });
    const ecritures = journal.getByRole("row", { name: new RegExp(VF22.facture) });
    // Le journal liste les écritures les plus récentes d'abord : celles que d'autres specs inscrivent le jour du tir repoussent les
    // écritures datées du jeu de démonstration aux pages suivantes (VF-57).
    await allerJusqua(journal, ecritures);
    await expect(ecritures.first()).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("les seuils d'alerte se lisent dans leur modale, sans être remplacés", async ({ page }) => {
    // Arrange
    await page.goto(VF22.chemin);

    // Act
    await page.getByRole("button", { name: VF22.libelles.seuils }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: VF22.libelles.titreSeuils });
    await expect(modale.getByLabel(VF22.libelles.seuilAvertissement)).not.toHaveValue("");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
    await modale.getByRole("button", { name: VF22.libelles.fermer }).click();
    await expect(modale).toBeHidden();
  });
});
