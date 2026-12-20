import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF14 } from "../src/donnees";

/**
 * VF-14 — alertes métier (EF-47) : carte « Alertes » de l'accueil, liste filtrée (adresse), facteurs dépliés, seuils du tenant
 * et refus d'un seuil hors bornes relié à son champ. Chaque état est contrôlé (axe-core, débordement, cibles, superposition) à
 * chaque largeur de référence ; rien n'est écrit.
 */
test.describe("VF-14 — alertes métier", () => {
  test("l'accueil montre la carte des alertes et mène à la liste complète", async ({ page }) => {
    // Act
    await page.goto(VF14.accueil);

    // Assert
    const carte = page.getByRole("region", { name: VF14.carte });
    await expect(carte).toBeVisible();
    await expect(carte.getByRole("link", { name: new RegExp(`^${VF14.toutes}`, "u") })).toHaveAttribute("href", VF14.chemin);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("la liste se filtre par état et garde le filtre dans l'adresse", async ({ page }) => {
    // Arrange
    await page.goto(VF14.chemin);
    await expect(page.getByRole("heading", { level: 1, name: VF14.titre })).toBeVisible();

    // Act
    await page.getByRole("combobox", { name: VF14.filtreEtat }).selectOption({ label: VF14.etatTraitee });

    // Assert
    await expect(page).toHaveURL(/etat=TRAITEE/u);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une gravité choisie dans l'adresse est reprise par son filtre", async ({ page }) => {
    // Act
    await page.goto(`${VF14.chemin}?gravite=CRITIQUE`);

    // Assert
    await expect(page.getByRole("combobox", { name: VF14.filtreGravite })).toHaveValue("CRITIQUE");
    await verifierConformite(page);
  });

  test("les seuils présentent chaque genre d'alerte et la recherche de denrée", async ({ page }) => {
    // Arrange
    await page.goto(VF14.cheminParametres);
    await expect(page.getByRole("heading", { level: 1, name: VF14.titreParametres })).toBeVisible();

    // Act
    await page.getByRole("searchbox", { name: VF14.rechercheDenree }).fill(VF14.texteDenree);

    // Assert
    // Sept genres depuis VF-41 (« Budget ») ; la région des abonnements par rôle (VF-50) a ses propres groupes.
    await expect(page.getByRole("region", { name: VF14.regionGenres }).getByRole("group")).toHaveCount(7);
    await expect(page.getByRole("status").filter({ hasText: /\d|Aucune/u }).first()).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("un seuil hors bornes est refusé et relié à son champ, sans rien écrire", async ({ page }) => {
    // Arrange
    await page.goto(VF14.cheminParametres);
    const seuil = page.getByRole("group", { name: VF14.reglageSurplus }).getByRole("textbox", { name: VF14.seuilPortions });
    await seuil.fill(VF14.seuilInvalide);

    // Act
    await page.getByRole("button", { name: VF14.enregistrer }).click();

    // Assert
    await expect(page.getByText(VF14.erreurSeuil)).toBeVisible();
    await expect(seuil).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
