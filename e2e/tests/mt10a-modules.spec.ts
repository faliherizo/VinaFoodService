import { expect, test, type APIRequestContext, type Page } from "../src/session";
import { ADRESSE_API, jetonOperateur, jetonPlateforme, jetonSujet, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { MT10A } from "../src/donnees";

const LOCATAIRES = `${ADRESSE_API}/api/v1/plateforme/locataires`;
const ACCES = `${ADRESSE_API}/api/v1/acces`;

/**
 * Tenant inscrit pour ce seul test (les largeurs s'exécutent en parallèle) ; son administrateur initial se dote d'un rôle portant les
 * permissions du module visé et du module requis. Rend l'identifiant du tenant.
 */
async function tenantAvecRole(request: APIRequestContext): Promise<string> {
  const operateur = { Authorization: `Bearer ${jetonPlateforme()}` };
  const inscription = await request.post(LOCATAIRES, { headers: operateur, data: { code: valeurUnique(MT10A.locataire.gabaritCode),
    nom: MT10A.locataire.nom, languesActives: MT10A.locataire.languesActives, fuseauHoraire: MT10A.locataire.fuseauHoraire,
    administrateurInitial: MT10A.locataire.administrateurInitial } });
  const tenant = ((await inscription.json()) as { id: string }).id;
  const admin = { Authorization: `Bearer ${jetonSujet(tenant, MT10A.locataire.administrateurInitial)}` };
  const role = await request.post(`${ACCES}/roles`, { headers: admin, data: { code: valeurUnique(MT10A.role.gabaritCode),
    nom: MT10A.role.nom, permissions: MT10A.role.permissions } });
  const utilisateur = await request.post(`${ACCES}/utilisateurs`, { headers: admin, data: { sujet: MT10A.locataire.administrateurInitial,
    nomAffiche: MT10A.locataire.nom } });
  const roleId = ((await role.json()) as { id: string }).id;
  const utilisateurId = ((await utilisateur.json()) as { id: string }).id;
  const attribution = await request.post(`${ACCES}/utilisateurs/${utilisateurId}/attributions`, { headers: admin, data: { roleId } });
  expect(attribution.status()).toBe(201);
  // Rattachement explicite au donneur d'ordre (ADR 0201) : sans lui, le rôle n'ouvre rien.
  const rattachement = await request.put(`${ACCES}/utilisateurs/${utilisateurId}/organisation`, { headers: admin, data: { donneurOrdre: true } });
  expect(rattachement.status()).toBe(204);
  return tenant;
}

/** Fiche du tenant dans la console, ouverte par l'opératrice ; modale des modules ouverte. */
async function ouvrirModules(page: Page, tenant: string): Promise<void> {
  await page.addInitScript((jeton) => { sessionStorage.setItem("vinafood.jeton-developpement", jeton); },
    jetonOperateur(MT10A.operateur.sujet, MT10A.operateur.permissions));
  await page.goto(`/plateforme/locataires/${tenant}`);
  await page.getByRole("button", { name: "Modifier les modules" }).click();
}

test.describe("MT-10 a — modules activables par tenant", () => {
  test("un module décoché dans la console est désactivé : ses routes sont refusées et ses droits retirés (CA-1, CA-2)",
    async ({ page, request }) => {
      // Arrange
      const tenant = await tenantAvecRole(request);
      await ouvrirModules(page, tenant);
      const modale = page.getByRole("dialog");
      await verifierConformite(page);
      await modale.getByRole("checkbox", { name: MT10A.module.libelle }).uncheck();

      // Act
      await modale.getByRole("button", { name: "Enregistrer les modules" }).click();

      // Assert
      await expect(page.getByRole("dialog")).toBeHidden();
      await expect(page.getByRole("row", { name: new RegExp(`^${MT10A.module.libelle} ${MT10A.attendus.desactive}`) })).toBeVisible();
      await verifierConformite(page);
      const utilisateur = { Authorization: `Bearer ${jetonSujet(tenant, MT10A.locataire.administrateurInitial)}` };
      expect((await request.get(`${ADRESSE_API}${MT10A.module.route}`, { headers: utilisateur })).status()).toBe(403);
      const session = (await (await request.get(`${ADRESSE_API}/api/v1/configuration/session`, { headers: utilisateur })).json()) as
        { permissions: string[] };
      expect(session.permissions).not.toContain(MT10A.module.permission);
      expect(session.permissions).toContain(MT10A.moduleRequis.permission);
    });

  /*
   * Aucune dépendance entre modules n'est configurée dans VinaFoodService (application.yml : vinafood.modules.dependances vide) :
   * le seul couple de dépendance déclaré par le socle a disparu avec ses modules de santé (VF-54). La règle reste couverte par les essais
   * unitaires du serveur ; ce scénario reprendra dès qu'une dépendance sera déclarée (question au client, fiche VF-54).
   */
  test.fixme("un module encore requis par un module actif ne se désactive pas, expliqué sous la liste (CA-4)", async ({ page, request }) => {
    // Arrange
    const tenant = await tenantAvecRole(request);
    await ouvrirModules(page, tenant);
    const modale = page.getByRole("dialog");
    await modale.getByRole("checkbox", { name: MT10A.moduleRequis.libelle }).uncheck();

    // Act
    await modale.getByRole("button", { name: "Enregistrer les modules" }).click();

    // Assert
    await expect(modale.getByText(MT10A.attendus.dependance)).toBeVisible();
    await verifierConformite(page);
  });
});
