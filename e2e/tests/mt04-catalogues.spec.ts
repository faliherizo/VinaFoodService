import { expect, test } from "../src/session";
import { ADRESSE_API, creerCatalogue, creerCorrespondance, creerValeur, jeton, valeurUnique } from "../src/api";
import { filtrerListe } from "../src/listes";
import { verifierConformite } from "../src/conformite";
import { MT04 } from "../src/donnees";

const { premiereValeur: ARACHIDES, secondeValeur: GLUTEN, attendus: ATTENDUS } = MT04;
const CATALOGUES = `${ADRESSE_API}/api/v1/referentiels/catalogues`;

function entetes(tenant: string) {
  return { Authorization: `Bearer ${jeton(tenant)}` };
}

/** MT-04 — catalogues et correspondances de codes : critères CA-1 à CA-5, CA-7 et CA-8. */
test.describe("MT-04 — catalogues et correspondances", () => {
  test("un catalogue créé dans la modale reçoit une valeur en vigueur (CA-1)", async ({ page }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    const valeur = valeurUnique(ARACHIDES.gabaritCode);
    await page.goto("/administration/catalogues");
    await page.getByRole("button", { name: "Nouveau catalogue" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(code);
    await modale.getByLabel("Libellé français").fill(MT04.catalogue.libelle);
    await modale.getByRole("button", { name: "Enregistrer le catalogue" }).click();
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Valeurs de ${code}` }).click();
    await modale.getByLabel("Code", { exact: true }).fill(valeur);
    await modale.getByLabel("Libellé français").fill(ARACHIDES.libelle);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Ajouter la valeur" }).click();

    // Assert
    await expect(modale.getByRole("row", { name: new RegExp(`^${valeur} — `) })).toContainText(ATTENDUS.enVigueur);
    await verifierConformite(page);
  });

  test(`${ARACHIDES.cas} : une valeur déjà présente est refusée avec un message qui dit quoi corriger (CA-2)`, async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    const valeur = valeurUnique(ARACHIDES.gabaritCode);
    const catalogue = await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    await creerValeur({ api: request, tenant: MT04.tenant, catalogue }, valeur, ARACHIDES.libelle);
    await page.goto("/administration/catalogues");
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Valeurs de ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(valeur);
    await modale.getByLabel("Libellé français").fill(ARACHIDES.libelle);

    // Act
    await modale.getByRole("button", { name: "Ajouter la valeur" }).click();

    // Assert
    await expect(modale.getByRole("alert")).toContainText(ATTENDUS.valeurDejaUtilisee);
    await verifierConformite(page);
  });

  test(`${ARACHIDES.cas} : une valeur retirée reste dans l'historique, hors vigueur (CA-3)`, async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    const valeur = valeurUnique(ARACHIDES.gabaritCode);
    const catalogue = await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    await creerValeur({ api: request, tenant: MT04.tenant, catalogue }, valeur, ARACHIDES.libelle);
    await page.goto("/administration/catalogues");
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Valeurs de ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByRole("button", { name: `Retirer ${valeur}` }).click();
    await modale.getByLabel("Date de retrait").fill(MT04.dateRetrait);

    // Act
    await modale.getByRole("button", { name: "Retirer la valeur" }).click();

    // Assert
    await expect(modale.getByRole("row", { name: new RegExp(`^${valeur} — `) })).toContainText(ATTENDUS.horsVigueur);
    await expect(modale.getByRole("button", { name: `Retirer ${valeur}` })).toHaveCount(0);
    await verifierConformite(page);
  });

  test("une correspondance créée dans la modale traduit le code source (CA-4)", async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    const valeur = valeurUnique(ARACHIDES.gabaritCode);
    const codeSource = valeurUnique(MT04.gabaritCodeSource);
    const catalogue = await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    await creerValeur({ api: request, tenant: MT04.tenant, catalogue }, valeur, ARACHIDES.libelle);
    await page.goto("/administration/catalogues");
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Correspondances de ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Système source").fill(MT04.systemeSource);
    await modale.getByLabel("Code source").fill(codeSource);
    await modale.getByLabel("Valeur du catalogue").selectOption({ label: `${valeur} — ${ARACHIDES.libelle}` });
    await modale.getByRole("button", { name: "Ajouter la correspondance" }).click();
    await expect(modale.getByRole("row", { name: new RegExp(codeSource) })).toContainText(ATTENDUS.enVigueur);
    await verifierConformite(page);

    // Act
    const resolution = await request.get(`${ADRESSE_API}/api/v1/referentiels/resolutions?systemeSource=${MT04.systemeSource}`
      + `&catalogue=${code}&codeSource=${codeSource}`, { headers: entetes(MT04.tenant) });

    // Assert
    expect(await resolution.json()).toMatchObject({ estResolu: true, valeur: { code: valeur } });
  });

  test("une cible non choisie est expliquée sous la liste des valeurs (CA-6)", async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    await page.goto("/administration/catalogues");
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Correspondances de ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Système source").fill(MT04.systemeSource);
    await modale.getByLabel("Code source").fill(valeurUnique(MT04.gabaritCodeSource));

    // Act
    await modale.getByRole("button", { name: "Ajouter la correspondance" }).click();

    // Assert
    await expect(modale.getByText(ATTENDUS.cibleRequise)).toBeVisible();
    await expect(modale.getByLabel("Valeur du catalogue")).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
  });

  test("une seconde correspondance est refusée ; remplacée, elle résout vers la nouvelle cible (CA-5)", async ({ request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    const origine = { systemeSource: MT04.systemeSource, codeSource: valeurUnique(MT04.gabaritCodeSource) };
    const catalogue = await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    const arachides = await creerValeur({ api: request, tenant: MT04.tenant, catalogue }, valeurUnique(ARACHIDES.gabaritCode), ARACHIDES.libelle);
    const gluten = await creerValeur({ api: request, tenant: MT04.tenant, catalogue }, valeurUnique(GLUTEN.gabaritCode), GLUTEN.libelle);
    const ancienne = await creerCorrespondance({ api: request, tenant: MT04.tenant, catalogue }, origine, arachides);
    const collision = await request.post(`${CATALOGUES}/${catalogue}/correspondances`,
      { headers: entetes(MT04.tenant), data: { ...origine, valeurId: gluten } });
    expect(collision.status()).toBe(409);
    await request.post(`${CATALOGUES}/${catalogue}/correspondances/${ancienne}/remplacement`,
      { headers: entetes(MT04.tenant), data: { valeurId: gluten, date: MT04.dateRemplacement } });

    // Act
    const resolution = await request.get(`${ADRESSE_API}/api/v1/referentiels/resolutions?systemeSource=${origine.systemeSource}`
      + `&catalogue=${code}&codeSource=${origine.codeSource}&date=${MT04.dateRemplacement}`, { headers: entetes(MT04.tenant) });

    // Assert
    expect(await resolution.json()).toMatchObject({ estResolu: true, valeur: { id: gluten } });
  });

  test("un catalogue d'un autre tenant est introuvable et ne résout rien (CA-8)", async ({ request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    const codeSource = valeurUnique(MT04.gabaritCodeSource);
    const catalogue = await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    const arachides = await creerValeur({ api: request, tenant: MT04.tenant, catalogue }, valeurUnique(ARACHIDES.gabaritCode), ARACHIDES.libelle);
    await creerCorrespondance({ api: request, tenant: MT04.tenant, catalogue }, { systemeSource: MT04.systemeSource, codeSource }, arachides);

    // Act
    const [valeurs, resolution] = await Promise.all([
      request.get(`${CATALOGUES}/${catalogue}/valeurs`, { headers: entetes(MT04.tenantVoisin) }),
      request.get(`${ADRESSE_API}/api/v1/referentiels/resolutions?systemeSource=${MT04.systemeSource}&catalogue=${code}`
        + `&codeSource=${codeSource}`, { headers: entetes(MT04.tenantVoisin) }),
    ]);

    // Assert
    expect(valeurs.status()).toBe(404);
    expect(await resolution.json()).toMatchObject({ estResolu: false });
  });

  test("un site créé avec un type du catalogue l'affiche dans la liste (CA-7)", async ({ page }) => {
    // Arrange
    const { typeInstallation: site } = MT04;
    const code = valeurUnique(site.gabaritCode);
    await page.goto(site.chemin);
    await page.getByRole("button", { name: site.nouveau, exact: true }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code", { exact: true }).fill(code);
    await modale.getByLabel("Nom", { exact: true }).fill(site.nom);
    await modale.getByLabel(site.champType).selectOption({ label: site.type });

    // Act
    await modale.getByRole("button", { name: site.enregistrer }).click();

    // Assert
    await filtrerListe(page, code);
    await expect(page.getByRole("row", { name: new RegExp(`${code} — `) })).toContainText(site.type);
    await verifierConformite(page);
  });

  test("MT-04 bis : les libellés d'un catalogue se modifient dans la modale, son code ne change pas (CA-1)", async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    await page.goto("/administration/catalogues");
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Modifier ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Libellé français").fill(MT04.donneesReference.libelleCatalogue);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Enregistrer les libellés" }).click();

    // Assert
    await expect(page.getByRole("cell", { name: `${code} — ${MT04.donneesReference.libelleCatalogue}` })).toBeVisible();
    await verifierConformite(page);
  });

  test(`MT-04 bis : ${ARACHIDES.cas} modifiée dans la modale affiche son libellé et son ordre (CA-7)`, async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    const valeur = valeurUnique(ARACHIDES.gabaritCode);
    const catalogue = await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    await creerValeur({ api: request, tenant: MT04.tenant, catalogue }, valeur, ARACHIDES.libelle);
    await page.goto("/administration/catalogues");
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Valeurs de ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByRole("button", { name: `Modifier ${valeur}` }).click();
    await modale.getByLabel("Libellé français").fill(MT04.donneesReference.libelleValeur);
    await modale.getByLabel("Ordre d'affichage (facultatif)").fill(MT04.donneesReference.ordreValeur);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Enregistrer la valeur" }).click();

    // Assert
    await expect(modale.getByRole("row", { name: new RegExp(`^${valeur} — `) }))
      .toContainText(`${MT04.donneesReference.libelleValeur}${MT04.donneesReference.ordreValeur}`);
  });

  test(`MT-04 bis : ${ARACHIDES.cas} suspendue dans la modale est affichée « Suspendue » (CA-3)`, async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    const valeur = valeurUnique(ARACHIDES.gabaritCode);
    const catalogue = await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    await creerValeur({ api: request, tenant: MT04.tenant, catalogue }, valeur, ARACHIDES.libelle);
    await page.goto("/administration/catalogues");
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Valeurs de ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByRole("button", { name: `Suspendre ${valeur}` }).click();
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: `Suspendre ${valeur}` }).click();

    // Assert
    await expect(modale.getByRole("row", { name: new RegExp(`^${valeur} — `) })).toContainText(ATTENDUS.suspendue);
    await expect(modale.getByRole("button", { name: `Réactiver ${valeur}` })).toBeVisible();
    await verifierConformite(page);
  });

  test(`MT-04 bis : la correspondance vers ${ARACHIDES.cas} suspendue résout encore (CA-4)`, async ({ request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    const codeSource = valeurUnique(MT04.gabaritCodeSource);
    const catalogue = await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    const arachides = await creerValeur({ api: request, tenant: MT04.tenant, catalogue }, valeurUnique(ARACHIDES.gabaritCode), ARACHIDES.libelle);
    await creerCorrespondance({ api: request, tenant: MT04.tenant, catalogue }, { systemeSource: MT04.systemeSource, codeSource }, arachides);
    await request.post(`${CATALOGUES}/${catalogue}/valeurs/${arachides}/suspension`, { headers: entetes(MT04.tenant) });

    // Act
    const resolution = await request.get(`${ADRESSE_API}/api/v1/referentiels/resolutions?systemeSource=${MT04.systemeSource}`
      + `&catalogue=${code}&codeSource=${codeSource}`, { headers: entetes(MT04.tenant) });

    // Assert
    expect(await resolution.json()).toMatchObject({ estResolu: true, valeur: { id: arachides, estSuspendue: true } });
  });

  test(`MT-04 bis : ${ARACHIDES.cas} suspendue est réactivée dans la modale (CA-5)`, async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    const valeur = valeurUnique(ARACHIDES.gabaritCode);
    const catalogue = await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    const arachides = await creerValeur({ api: request, tenant: MT04.tenant, catalogue }, valeur, ARACHIDES.libelle);
    await request.post(`${CATALOGUES}/${catalogue}/valeurs/${arachides}/suspension`, { headers: entetes(MT04.tenant) });
    await page.goto("/administration/catalogues");
    await filtrerListe(page, code);
    await page.getByRole("button", { name: `Valeurs de ${code}` }).click();
    const modale = page.getByRole("dialog");
    await modale.getByRole("button", { name: `Réactiver ${valeur}` }).click();

    // Act
    await modale.getByRole("button", { name: `Réactiver ${valeur}` }).click();

    // Assert
    await expect(modale.getByRole("row", { name: new RegExp(`^${valeur} — `) })).toContainText(ATTENDUS.enVigueur);
    await expect(modale.getByRole("button", { name: `Suspendre ${valeur}` })).toBeVisible();
  });

  test(`MT-04 bis : ${ARACHIDES.cas} déjà suspendue est refusée avec un code stable (CA-6)`, async ({ request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    const catalogue = await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    const arachides = await creerValeur({ api: request, tenant: MT04.tenant, catalogue }, valeurUnique(ARACHIDES.gabaritCode), ARACHIDES.libelle);
    const suspension = `${CATALOGUES}/${catalogue}/valeurs/${arachides}/suspension`;
    await request.post(suspension, { headers: entetes(MT04.tenant) });

    // Act
    const seconde = await request.post(suspension, { headers: entetes(MT04.tenant) });

    // Assert
    expect(seconde.status()).toBe(422);
    expect(await seconde.json()).toMatchObject({ code: ATTENDUS.dejaSuspendue });
  });

  test(`MT-04 bis : ${ARACHIDES.cas} d'un autre tenant est introuvable pour la suspension (CA-8)`, async ({ request }) => {
    // Arrange
    const code = valeurUnique(MT04.catalogue.gabaritCode);
    const catalogue = await creerCatalogue(request, MT04.tenant, code, MT04.catalogue.libelle);
    const arachides = await creerValeur({ api: request, tenant: MT04.tenant, catalogue }, valeurUnique(ARACHIDES.gabaritCode), ARACHIDES.libelle);

    // Act
    const voisin = await request.post(`${CATALOGUES}/${catalogue}/valeurs/${arachides}/suspension`, { headers: entetes(MT04.tenantVoisin) });

    // Assert
    expect(voisin.status()).toBe(404);
  });
});
