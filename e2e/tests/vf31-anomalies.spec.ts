import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF31 } from "../src/donnees";

/**
 * VF-31 — anomalies de saisie (EF-63) et journal d'audit des saisies (EF-62), maquette 24 : onglets des journaux, filtres dans
 * l'adresse, refus d'une période inversée relié à son champ ; export CSV des anomalies filtrées (VF-83). Le contenu des listes
 * dépend de l'instant (anomalies calculées à la lecture) : les tirs ne vérifient que ce qui ne varie pas, et rien n'est écrit (l'export
 * est une lecture). Chaque état est contrôlé (axe-core, débordement, cibles, superposition) à chaque largeur de référence.
 */
test.describe("VF-31 — anomalies et journal des saisies", () => {
  test("les anomalies s'ouvrent sous les onglets des journaux", async ({ page }) => {
    // Act
    await page.goto(VF31.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF31.titre })).toBeVisible();
    const onglets = page.getByRole("navigation", { name: VF31.onglets });
    await expect(onglets.getByRole("link", { name: VF31.ongletAnomalies, exact: true })).toHaveAttribute("aria-current", "page");
    await expect(onglets.getByRole("link", { name: VF31.ongletSaisies })).toHaveAttribute("href", VF31.cheminSaisies);
    await expect(onglets.getByRole("link", { name: VF31.ongletConfiguration })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la liste se filtre par type et par état, et garde les filtres dans l'adresse", async ({ page }) => {
    // Arrange
    await page.goto(VF31.chemin);
    await page.getByRole("combobox", { name: VF31.filtreType }).selectOption({ label: VF31.typeHorsNorme });

    // Act
    await page.getByRole("combobox", { name: VF31.filtreEtat }).selectOption({ label: VF31.etatExclue });

    // Assert
    await expect(page).toHaveURL(/type=ECART_HORS_NORME&etat=EXCLUE/u);
    await expect(page.getByRole("status").filter({ hasText: /\d{4}/u }).first()).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("les anomalies filtrées s'exportent en CSV, filtres de l'écran compris (VF-83)", async ({ page }) => {
    // Arrange
    await page.goto(VF31.chemin);
    await page.getByRole("combobox", { name: VF31.filtreType }).selectOption({ label: VF31.typeCorrections });
    await expect(page).toHaveURL(/type=CORRECTIONS_REPETEES/u);
    const demande = page.waitForRequest((requete) => requete.url().includes("/anomalies/export.csv"));
    const telechargement = page.waitForEvent("download");

    // Act
    await page.getByRole("button", { name: VF31.exporter, exact: true }).click();

    // Assert
    expect((await demande).url()).toContain("type=CORRECTIONS_REPETEES");
    expect((await telechargement).suggestedFilename()).toMatch(/^anomalies-\d{4}-\d{2}-\d{2}\.csv$/u);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le journal des saisies se filtre par nature", async ({ page }) => {
    // Arrange
    await page.goto(VF31.cheminSaisies);
    await expect(page.getByRole("heading", { level: 1, name: VF31.titreSaisies })).toBeVisible();
    await page.getByRole("combobox", { name: VF31.filtreNature }).selectOption({ label: VF31.naturePresences });

    // Act
    await page.getByRole("button", { name: VF31.filtrer }).click();

    // Assert
    await expect(page).toHaveURL(/nature=prevision\.presence-reelle/u);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une période inversée est refusée et reliée à sa fin", async ({ page }) => {
    // Arrange
    await page.goto(VF31.cheminSaisies);
    await page.getByLabel(VF31.debut, { exact: true }).fill(VF31.debutFictif);
    await page.getByLabel(VF31.fin, { exact: true }).fill(VF31.finFictive);

    // Act
    await page.getByRole("button", { name: VF31.filtrer }).click();

    // Assert
    await expect(page.getByText(VF31.erreurPeriode)).toBeVisible();
    await expect(page.getByLabel(VF31.fin, { exact: true })).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
