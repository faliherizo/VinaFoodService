import { expect, test, type APIRequestContext } from "../src/session";
import { ADRESSE_API, jetonOperateur, valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { MT10C } from "../src/donnees";

const PLATEFORME = `${ADRESSE_API}/api/v1/plateforme`;
const operateur = () => ({ Authorization: `Bearer ${jetonOperateur(MT10C.operateur.sujet, MT10C.operateur.permissions)}` });

/** Tenant inscrit pour ce seul test et abonné à une offre tarifée (Arrange par l'API) ; rend son nom. */
async function tenantAbonne(request: APIRequestContext): Promise<string> {
  const code = valeurUnique(MT10C.locataire.gabaritCode);
  const nom = `${MT10C.locataire.gabaritNom} ${code}`;
  const inscription = await request.post(`${PLATEFORME}/locataires`, { headers: operateur(), data: { code, nom,
    languesActives: MT10C.locataire.languesActives, fuseauHoraire: MT10C.locataire.fuseauHoraire, administrateurInitial: MT10C.locataire.administrateurInitial } });
  const tenant = ((await inscription.json()) as { id: string }).id;
  const creation = await request.post(`${PLATEFORME}/offres`, { headers: operateur(), data: { code: valeurUnique(MT10C.offre.gabaritCode),
    nom: MT10C.offre.nom, modulesInclus: MT10C.offre.modulesInclus, licencesIncluses: MT10C.offre.licencesIncluses } });
  const offre = ((await creation.json()) as { id: string }).id;
  expect((await request.post(`${PLATEFORME}/offres/${offre}/tarif`, { headers: operateur(), data: MT10C.offre.tarif })).status()).toBe(204);
  expect((await request.post(`${PLATEFORME}/locataires/${tenant}/abonnement`, { headers: operateur(), data: { offre } })).status()).toBe(204);
  return nom;
}

test.describe("MT-10 c — préfacturation des tenants", () => {
  test("la taxe saisie s'applique, la préfacture calculée est validée puis exportée en XLSX (CA-1, CA-3)", async ({ page, request }) => {
    // Arrange
    const nom = await tenantAbonne(request);
    const codeTaxe = valeurUnique(MT10C.taxe.gabaritCode);
    await page.addInitScript((jeton) => { sessionStorage.setItem("vinafood.jeton-developpement", jeton); },
      jetonOperateur(MT10C.operateur.sujet, MT10C.operateur.permissions));
    await page.goto("/plateforme/facturation");
    await page.getByRole("button", { name: "Nouvelle taxe" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Code de la taxe").fill(codeTaxe);
    await modale.getByLabel("Libellé imprimé").fill(MT10C.taxe.libelle);
    await modale.getByLabel("Taux (%)").fill(MT10C.taxe.taux);
    await modale.getByLabel("Rang d'application").fill(MT10C.taxe.ordre);
    await verifierConformite(page);
    await modale.getByRole("button", { name: "Enregistrer la taxe" }).click();
    await expect(page.getByRole("dialog")).toBeHidden();
    await page.getByRole("textbox", { name: "Période", exact: true }).fill(MT10C.periode);
    await page.getByRole("button", { name: "Calculer la période" }).click();
    const ligne = page.getByRole("row", { name: new RegExp(nom) });
    await expect(ligne).toContainText(MT10C.attendus.abonnement);
    await expect(ligne).toContainText(MT10C.attendus.brouillon);
    await verifierConformite(page);
    await page.getByRole("button", { name: `Valider la préfacture de ${nom}` }).click();
    await page.getByRole("dialog").getByRole("button", { name: "Valider la préfacture" }).click();
    await expect(ligne).toContainText(MT10C.operateur.sujet);
    const telechargement = page.waitForEvent("download");

    // Act
    await page.getByRole("button", { name: "Exporter les préfactures validées (XLSX)" }).click();

    // Assert
    expect((await telechargement).suggestedFilename()).toBe(MT10C.attendus.fichierXlsx);
    await verifierConformite(page);
  });

  test("une préfacture validée ne se revalide pas (CA-3)", async ({ request }) => {
    // Arrange
    const nom = await tenantAbonne(request);
    await request.post(`${PLATEFORME}/prefactures/calcul`, { headers: operateur(), data: { periode: MT10C.periode } });
    const prefactures = (await (await request.get(`${PLATEFORME}/prefactures?periode=${MT10C.periode}`, { headers: operateur() })).json()) as
      { id: string; nomLocataire: string; total: number }[];
    const prefacture = prefactures.find((candidate) => candidate.nomLocataire === nom);
    expect((await request.post(`${PLATEFORME}/prefactures/${String(prefacture?.id)}/validation`, { headers: operateur() })).status()).toBe(204);

    // Act
    const revalidation = await request.post(`${PLATEFORME}/prefactures/${String(prefacture?.id)}/validation`, { headers: operateur() });

    // Assert
    expect(revalidation.status()).toBe(409);
    expect(((await revalidation.json()) as { code: string }).code).toBe(MT10C.attendus.dejaValidee);
  });
});
