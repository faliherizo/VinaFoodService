import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF25 } from "../src/donnees";

/**
 * VF-25 — tableaux de bord par profil (EF-60) : profil proposé, changement de profil au clavier, direction comparée avec la
 * définition d'un indicateur ouverte, organisation sans choix de site, profil inconnu. Chaque état est contrôlé (axe-core,
 * débordement, cibles, superposition) à chaque largeur de référence ; rien n'est écrit.
 */
test.describe("VF-25 — tableaux de bord par profil", () => {
  test("le profil le plus proche du terrain est proposé, avec ses indicateurs et le choix du site", async ({ page }) => {
    // Act
    await page.goto(VF25.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF25.titre })).toBeVisible();
    const profils = page.getByRole("tablist", { name: VF25.profils });
    await expect(profils.getByRole("tab", { name: VF25.terrain })).toHaveAttribute("aria-selected", "true");
    await expect(page.getByRole("list", { name: VF25.indicateurs }).getByRole("listitem").first()).toBeVisible();
    await expect(page.getByRole("combobox", { name: VF25.site })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("les flèches passent au profil suivant et l'écrivent dans l'adresse", async ({ page }) => {
    // Arrange
    await page.goto(VF25.chemin);
    const terrain = page.getByRole("tab", { name: VF25.terrain });
    await expect(terrain).toHaveAttribute("aria-selected", "true");
    await terrain.focus();

    // Act
    await page.keyboard.press("ArrowRight");

    // Assert
    await expect(page.getByRole("tab", { name: VF25.gestionnaire })).toHaveAttribute("aria-selected", "true");
    await expect(page.getByRole("tab", { name: VF25.gestionnaire })).toBeFocused();
    await expect(page).toHaveURL(/profil=GESTIONNAIRE/u);
    await verifierConformite(page);
  });

  test("la direction voit le mois et la définition d'un indicateur, facteurs compris", async ({ page }) => {
    // Arrange
    await page.goto(`${VF25.chemin}?profil=DIRECTION`);
    const cout = page.getByRole("listitem", { name: new RegExp(`^${VF25.coutServi}`, "u") });

    // Act
    await cout.getByText(VF25.definition).click();

    // Assert
    await expect(page.getByRole("tab", { name: VF25.direction })).toHaveAttribute("aria-selected", "true");
    await expect(cout.locator("details")).toHaveAttribute("open", "");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("l'organisation se lit consolidée, sans choix de site", async ({ page }) => {
    // Act
    await page.goto(`${VF25.chemin}?profil=ORGANISATION`);

    // Assert
    await expect(page.getByRole("tab", { name: VF25.organisation })).toHaveAttribute("aria-selected", "true");
    await expect(page.getByRole("combobox", { name: VF25.site })).toHaveCount(0);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("un profil inconnu dans l'adresse revient au premier profil offert", async ({ page }) => {
    // Act
    await page.goto(VF25.cheminProfilInconnu);

    // Assert : `choixDemande` écarte une valeur hors des profils connus ; le serveur n'est jamais interrogé avec elle.
    await expect(page.getByRole("tablist", { name: VF25.profils }).getByRole("tab", { name: VF25.terrain }))
      .toHaveAttribute("aria-selected", "true");
    await expect(page.getByRole("alert")).toHaveCount(0);
    await verifierConformite(page);
  });
});
