import { expect, test, type APIRequestContext, type Page } from "../src/session";
import { ADRESSE_API, jetonOperateur, jetonSujet, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { MT10B } from "../src/donnees";

const PLATEFORME = `${ADRESSE_API}/api/v1/plateforme`;
const ACCES = `${ADRESSE_API}/api/v1/acces`;
const operateur = () => ({ Authorization: `Bearer ${jetonOperateur(MT10B.operateur.sujet, MT10B.operateur.permissions)}` });
const administrateur = (tenant: string) => ({ Authorization: `Bearer ${jetonSujet(tenant, MT10B.locataire.administrateurInitial)}` });

/** Tenant inscrit pour ce seul test, dont l'administrateur initial est un utilisateur actif (une licence) doté du rôle de test. */
async function tenantAvecAdministrateur(request: APIRequestContext): Promise<string> {
  const inscription = await request.post(`${PLATEFORME}/locataires`, { headers: operateur(), data: { code: valeurUnique(MT10B.locataire.gabaritCode),
    nom: MT10B.locataire.nom, languesActives: MT10B.locataire.languesActives, fuseauHoraire: MT10B.locataire.fuseauHoraire,
    administrateurInitial: MT10B.locataire.administrateurInitial } });
  const tenant = ((await inscription.json()) as { id: string }).id;
  const role = await request.post(`${ACCES}/roles`, { headers: administrateur(tenant), data: { code: valeurUnique(MT10B.role.gabaritCode),
    nom: MT10B.role.nom, permissions: MT10B.role.permissions } });
  const utilisateur = await request.post(`${ACCES}/utilisateurs`, { headers: administrateur(tenant),
    data: { sujet: MT10B.locataire.administrateurInitial, nomAffiche: MT10B.locataire.nom } });
  const roleId = ((await role.json()) as { id: string }).id;
  const utilisateurId = ((await utilisateur.json()) as { id: string }).id;
  const attribution = await request.post(`${ACCES}/utilisateurs/${utilisateurId}/attributions`, { headers: administrateur(tenant), data: { roleId } });
  expect(attribution.status()).toBe(201);
  // Rattachement explicite au donneur d'ordre (ADR 0201) : sans lui, le rôle n'ouvre rien.
  const rattachement = await request.put(`${ACCES}/utilisateurs/${utilisateurId}/organisation`, { headers: administrateur(tenant),
    data: { donneurOrdre: true } });
  expect(rattachement.status()).toBe(204);
  return tenant;
}

/** Offre créée puis attribuée au tenant par l'API (Arrange). */
async function attribuerOffre(request: APIRequestContext, tenant: string, offre: Record<string, unknown>): Promise<void> {
  const creation = await request.post(`${PLATEFORME}/offres`, { headers: operateur(), data: offre });
  expect(creation.status()).toBe(201);
  const id = ((await creation.json()) as { id: string }).id;
  expect((await request.post(`${PLATEFORME}/locataires/${tenant}/abonnement`, { headers: operateur(), data: { offre: id } })).status()).toBe(204);
}

async function ouvrirConsole(page: Page, chemin: string): Promise<void> {
  await page.addInitScript((jeton) => { sessionStorage.setItem("vinafood.jeton-developpement", jeton); },
    jetonOperateur(MT10B.operateur.sujet, MT10B.operateur.permissions));
  await page.goto(chemin);
}

test.describe("MT-10 b — offres et licences nommées", () => {
  test("l'offre composée dans la console, attribuée au tenant, désactive son module optionnel (CA-1, CA-3, CA-5)", async ({ page, request }) => {
    // Arrange
    const tenant = await tenantAvecAdministrateur(request);
    const code = valeurUnique(MT10B.offre.gabaritCode);
    await ouvrirConsole(page, "/plateforme/offres");
    await page.getByRole("button", { name: "Nouvelle offre" }).click();
    const creation = page.getByRole("dialog");
    await creation.getByLabel("Code de l'offre").fill(code);
    await creation.getByLabel("Nom de l'offre").fill(MT10B.offre.nom);
    await creation.getByLabel("Licences incluses").fill(String(MT10B.offre.licencesIncluses));
    await creation.getByLabel(MT10B.offre.inclus.libelle).selectOption({ label: MT10B.attendus.inclus });
    await creation.getByLabel(MT10B.offre.optionnel.libelle).selectOption({ label: MT10B.attendus.optionnel });
    await verifierConformite(page);
    await creation.getByRole("button", { name: "Enregistrer l'offre" }).click();
    await expect(page.getByRole("row", { name: new RegExp(`^${code} ${MT10B.offre.nom}`) })).toBeVisible();
    await verifierConformite(page);
    await page.goto(`/plateforme/locataires/${tenant}`);
    await page.getByRole("button", { name: "Attribuer une offre" }).click();
    const attribution = page.getByRole("dialog");
    await attribution.getByLabel("Offre").selectOption({ label: `${MT10B.offre.nom} (${code})` });

    // Act
    await attribution.getByRole("button", { name: "Attribuer une offre" }).click();

    // Assert
    await expect(page.getByRole("dialog")).toBeHidden();
    await expect(page.getByText(`${MT10B.offre.nom} (${code})`)).toBeVisible();
    await expect(page.getByRole("row", { name: new RegExp(`^${MT10B.offre.optionnel.libelle} ${MT10B.attendus.desactive}`) })).toBeVisible();
    await verifierConformite(page);
    const session = (await (await request.get(`${ADRESSE_API}/api/v1/configuration/session`, { headers: administrateur(tenant) })).json()) as
      { permissions: string[] };
    expect(session.permissions).not.toContain(MT10B.offre.optionnel.permission);
  });

  test("un module hors de l'offre ne s'active pas depuis la console (CA-3)", async ({ page, request }) => {
    // Arrange
    const tenant = await tenantAvecAdministrateur(request);
    await attribuerOffre(request, tenant, { code: valeurUnique(MT10B.offre.gabaritCode), nom: MT10B.offre.nom,
      modulesInclus: [MT10B.offre.inclus.code], modulesOptionnels: [MT10B.offre.optionnel.code], licencesIncluses: MT10B.offre.licencesIncluses });
    await ouvrirConsole(page, `/plateforme/locataires/${tenant}`);
    await page.getByRole("button", { name: "Modifier les modules" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByRole("checkbox", { name: MT10B.moduleHorsOffre.libelle }).check();

    // Act
    await modale.getByRole("button", { name: "Enregistrer les modules" }).click();

    // Assert
    await expect(modale.getByText(MT10B.attendus.horsOffre)).toBeVisible();
    await verifierConformite(page);
  });

  test("au plafond de son offre, le tenant ne peut plus inscrire d'utilisateur (CA-4)", async ({ page, request }) => {
    // Arrange
    const tenant = await tenantAvecAdministrateur(request);
    await attribuerOffre(request, tenant, { code: valeurUnique(MT10B.offrePlafonnee.gabaritCode), nom: MT10B.offrePlafonnee.nom,
      licencesIncluses: MT10B.offrePlafonnee.licencesIncluses, plafondLicences: MT10B.offrePlafonnee.plafondLicences });

    // Act
    const inscription = await request.post(`${ACCES}/utilisateurs`, { headers: administrateur(tenant),
      data: { sujet: valeurUnique(MT10B.nouvelUtilisateur.gabaritSujet), nomAffiche: MT10B.nouvelUtilisateur.nomAffiche } });

    // Assert
    expect(inscription.status()).toBe(409);
    expect(((await inscription.json()) as { code: string }).code).toBe(MT10B.attendus.plafondAtteint);
    await ouvrirConsole(page, `/plateforme/locataires/${tenant}`);
    await expect(page.getByText("Plafond de licences").locator("xpath=following-sibling::dd")).toHaveText(String(MT10B.offrePlafonnee.plafondLicences));
    await verifierConformite(page);
  });
});
