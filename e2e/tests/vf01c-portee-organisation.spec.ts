import { expect, test, type APIRequestContext, type Page } from "../src/session";
import {
  ADRESSE_API, affecterPartenaire, creerPartenaire, inscrireAvecRole, installationFixe, jetonSujet, rattacherOrganisation, valeurUnique,
} from "../src/api";
import { allerJusqua } from "../src/listes";
import { verifierConformite } from "../src/conformite";
import { VF01C } from "../src/donnees";

const { site: SITE, prestataire: PRESTATAIRE, role: ROLE, utilisateur: UTILISATEUR, libelles: LIBELLES, attendus: ATTENDUS } = VF01C;

interface Cheffe { readonly id: string; readonly sujet: string; readonly nom: string; readonly prestataire: string; readonly code: string }

/** Une cheffe au rôle valant sur tout le tenant et un prestataire qui dessert le site fixe (Arrange par l'API). */
async function preparer(request: APIRequestContext): Promise<Cheffe> {
  const sujet = valeurUnique(UTILISATEUR.gabaritSujet);
  const nom = `${UTILISATEUR.nomAffiche} ${sujet}`;
  const code = valeurUnique(PRESTATAIRE.gabaritCode);
  const site = await installationFixe(request, VF01C.tenant, SITE);
  const prestataire = await creerPartenaire(request, VF01C.tenant, { code, nom: PRESTATAIRE.nom, nature: "PRESTATAIRE" });
  await affecterPartenaire(request, VF01C.tenant, prestataire, { installationId: site, debut: VF01C.affectation.debut });
  const id = await inscrireAvecRole(request, VF01C.tenant, { sujet, nomAffiche: nom,
    role: { code: valeurUnique(ROLE.gabaritCode), nom: ROLE.nom, permissions: [ROLE.permission] } });
  return { id, sujet, nom, prestataire, code };
}

/** Lecture des sites par l'utilisateur avec son propre jeton : la portée est résolue côté serveur à chaque requête. */
function lireLesSites(request: APIRequestContext, sujet: string) {
  return request.get(`${ADRESSE_API}/api/v1/installations`, { headers: { Authorization: `Bearer ${jetonSujet(VF01C.tenant, sujet)}` } });
}

async function sitesLusPar(request: APIRequestContext, sujet: string): Promise<string[]> {
  const reponse = await lireLesSites(request, sujet);
  expect(reponse.status()).toBe(200);
  return ((await reponse.json()) as { code: string }[]).map((site) => site.code);
}

/** Ouvre la modale « Organisation de … » de la cheffe et la renvoie. */
async function ouvrirModale(page: Page, cheffe: Cheffe) {
  await page.goto("/administration/acces");
  const bouton = page.getByRole("button", { name: LIBELLES.action.replace("{nom}", cheffe.nom), exact: true });
  await allerJusqua(page.getByRole("region", { name: LIBELLES.region }), bouton);
  await bouton.click();
  return page.getByRole("dialog");
}

function libelleOption(cheffe: Cheffe): string {
  return LIBELLES.option.replace("{code}", cheffe.code).replace("{nom}", PRESTATAIRE.nom).replace("{nature}", ATTENDUS.nature);
}

/** VF-01c et VF-85 — rattachement explicite d'un utilisateur, chaque état contrôlé par axe-core (ADR 0201). */
test.describe("VF-01c — portée d'organisation", () => {
  test("une cheffe rattachée au prestataire ne lit plus que le site qu'il dessert (CA-1, CA-3, CA-7)", async ({ page, request }) => {
    // Arrange
    const cheffe = await preparer(request);
    expect((await sitesLusPar(request, cheffe.sujet)).length).toBeGreaterThan(1);
    const modale = await ouvrirModale(page, cheffe);
    await expect(modale.getByText(ATTENDUS.donneurOrdre)).toBeVisible();
    await verifierConformite(page);
    await modale.getByLabel(LIBELLES.champ, { exact: true }).selectOption({ label: libelleOption(cheffe) });

    // Act
    await modale.getByRole("button", { name: LIBELLES.enregistrer }).click();

    // Assert
    await expect(modale).toBeHidden();
    expect(await sitesLusPar(request, cheffe.sujet)).toEqual([SITE.code]);
  });

  test("rattachée de nouveau au donneur d'ordre, la cheffe retrouve la portée de son rôle (CA-1, CA-5)", async ({ page, request }) => {
    // Arrange
    const cheffe = await preparer(request);
    await rattacherOrganisation(request, VF01C.tenant, cheffe.id, cheffe.prestataire);
    const modale = await ouvrirModale(page, cheffe);
    await expect(modale.getByText(LIBELLES.actuelle.replace("{organisation}", libelleOption(cheffe)))).toBeVisible();
    await verifierConformite(page);
    await modale.getByLabel(LIBELLES.champ, { exact: true }).selectOption({ label: LIBELLES.optionDonneurOrdre });

    // Act
    await modale.getByRole("button", { name: LIBELLES.enregistrer }).click();

    // Assert
    await expect(modale).toBeHidden();
    expect((await sitesLusPar(request, cheffe.sujet)).length).toBeGreaterThan(1);
  });

  test("au terme de son rattachement, la cheffe n'a plus aucun accès (VF-85, CA-2, CA-5)", async ({ page, request }) => {
    // Arrange
    const cheffe = await preparer(request);
    const modale = await ouvrirModale(page, cheffe);
    await expect(modale.getByText(ATTENDUS.donneurOrdre)).toBeVisible();

    // Act
    await modale.getByRole("button", { name: LIBELLES.mettreFin }).click();

    // Assert
    await expect(modale).toBeHidden();
    expect((await lireLesSites(request, cheffe.sujet)).status()).toBe(403);
    const rouverte = await ouvrirModale(page, cheffe);
    await expect(rouverte.getByText(ATTENDUS.aucun)).toBeVisible();
    await verifierConformite(page);
  });
});
