import { expect, test } from "../src/session";
import { ADRESSE_API, jetonSujet } from "../src/api";
import { EF014 } from "../src/donnees";

/**
 * EF-014 — création, modification et validation selon les droits accordés : un même tenant, deux utilisateurs de démonstration ;
 * chaque accès est jugé par le serveur d'après les rôles du sujet (MT-07), jamais d'après l'interface.
 */
test.describe("EF-014 — droits de création, modification et validation", () => {
  for (const acces of EF014.acces) {
    test(`« ${acces.sujet} » : ${acces.action} → ${String(acces.statut)}`, async ({ request }) => {
      // Arrange
      const autorisation = { Authorization: `Bearer ${jetonSujet(EF014.tenant, acces.sujet)}` };

      // Act
      const reponse = await request.fetch(`${ADRESSE_API}${acces.chemin}`, { method: acces.methode, headers: autorisation, data: acces.corps });

      // Assert
      expect(reponse.status()).toBe(acces.statut);
    });
  }

  /* Menu déployé : il ne l'est d'office qu'en grand écran ; le menu replié des petites largeurs est couvert par « ecrans ». */
  test.describe("menu adapté au rôle", () => {
    test.use({ viewport: { width: 1280, height: 900 } });

    test("le menu de l'approbateur propose ce que son rôle permet, et seulement cela", async ({ page }) => {
      // Arrange
      await page.addInitScript((jeton) => { sessionStorage.setItem("vinafood.jeton-developpement", jeton); }, jetonSujet(EF014.tenant, EF014.approbateur));

      // Act
      await page.goto("/");

      // Assert
      const navigation = page.getByRole("navigation", { name: "Navigation principale" });
      await expect(navigation.getByRole("link", { name: EF014.navigation.lienPermis })).toBeVisible();
      await expect(navigation.getByRole("link", { name: EF014.navigation.lienRefuse })).toHaveCount(0);
    });
  });
});
