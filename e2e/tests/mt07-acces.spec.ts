import { expect, test } from "../src/session";
import { ADRESSE_API, jetonSujet, valeurUnique } from "../src/api";
import { allerJusqua } from "../src/listes";
import { verifierConformite } from "../src/conformite";
import { MT07 } from "../src/donnees";

/** MT-07 — rôles, utilisateurs, attributions dans l'interface ; droits vérifiés par l'API avec le jeton de l'utilisateur. */
test.describe("MT-07 — accès et rôles", () => {
  test("un rôle attribué dans l'interface donne ses droits, et les retire à la révocation (CA-1, CA-4)", async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(MT07.role.gabaritCode);
    const sujet = valeurUnique(MT07.utilisateur.gabaritSujet);
    const nom = `${MT07.utilisateur.nomAffiche} ${sujet}`;
    await page.goto("/administration/acces");
    await page.getByRole("button", { name: "Nouveau rôle" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(code);
    await modale.getByLabel("Nom", { exact: true }).fill(MT07.role.nom);
    await modale.getByRole("checkbox", { name: MT07.role.permission }).check();
    await verifierConformite(page);
    await modale.getByRole("button", { name: "Enregistrer le rôle" }).click();
    await page.getByRole("button", { name: "Nouvel utilisateur" }).click();
    await modale.getByLabel("Identifiant de connexion").fill(sujet);
    await modale.getByLabel("Nom affiché").fill(nom);
    await modale.getByRole("button", { name: "Inscrire l'utilisateur" }).click();
    await allerJusqua(page.getByRole("region", { name: "Utilisateurs" }), page.getByRole("button", { name: `Accès de ${nom}`, exact: true }));
    await page.getByRole("button", { name: `Accès de ${nom}`, exact: true }).click();
    await modale.getByLabel("Rôle", { exact: true }).selectOption({ label: `${code} — ${MT07.role.nom}` });
    await modale.getByRole("button", { name: "Attribuer le rôle" }).click();
    await expect(modale.getByText(`${code} — ${MT07.attendus.toutLeTenant}`)).toBeVisible();
    await verifierConformite(page);
    const accorde = await request.get(`${ADRESSE_API}/api/v1/installations`,
      { headers: { Authorization: `Bearer ${jetonSujet(MT07.tenant, sujet)}` } });
    expect(accorde.status()).toBe(200);

    // Act
    await modale.getByRole("button", { name: `Retirer le rôle ${code}` }).click();

    // Assert
    await expect(modale.getByText(`${code} — ${MT07.attendus.toutLeTenant}`)).toBeHidden();
    const refuse = await request.get(`${ADRESSE_API}/api/v1/installations`,
      { headers: { Authorization: `Bearer ${jetonSujet(MT07.tenant, sujet)}` } });
    expect(refuse.status()).toBe(403);
  });
});
