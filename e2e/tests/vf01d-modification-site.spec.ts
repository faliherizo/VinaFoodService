import { expect, test, type APIRequestContext, type Page } from "../src/session";
import { affecterPartenaire, creerInstallation, creerPartenaire, renommerInstallationParAutreSession, valeurUnique } from "../src/api";
import { filtrerListe } from "../src/listes";
import { verifierConformite } from "../src/conformite";
import { VF01D } from "../src/donnees";

const { site: SITE, modification: MODIFICATION, attendus: ATTENDUS } = VF01D;
const CHEMIN = "/administration/installations";

/** Crée un site neuf par l'API, puis ouvre sa modale de modification. */
async function ouvrirModification(page: Page, request: APIRequestContext) {
  const code = valeurUnique(SITE.gabaritCode);
  const id = await creerInstallation(request, VF01D.tenant, code, SITE.nom);
  await page.goto(CHEMIN);
  await filtrerListe(page, code);
  await page.getByRole("button", { name: `Modifier ${code}` }).click();
  return { code, id, modale: page.getByRole("dialog") };
}

/** VF-01d — modification d'un site sous verrou optimiste (ADR 0040) ; fermeture qui termine les affectations. */
test.describe("VF-01d — modification d'un site", () => {
  test("le site est renommé, change de fuseau et de capacité (CA-1)", async ({ page, request }) => {
    // Arrange
    const { code, modale } = await ouvrirModification(page, request);
    await expect(modale.getByLabel("Nom", { exact: true })).toHaveValue(SITE.nom);
    await modale.getByLabel("Nom", { exact: true }).fill(MODIFICATION.nom);
    await modale.getByLabel("Fuseau horaire").selectOption(MODIFICATION.fuseau);
    await modale.getByLabel("Capacité (couverts par repas, facultatif)").fill(MODIFICATION.capacite);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Enregistrer les modifications" }).click();

    // Assert
    await expect(modale).toBeHidden();
    const ligne = page.getByRole("row", { name: new RegExp(`^${code} — `) });
    await expect(ligne).toContainText(`${code} — ${MODIFICATION.nom}`);
    await expect(ligne).toContainText(ATTENDUS.ligneModifiee);
    await verifierConformite(page);
  });

  test("une modification sur une version dépassée nomme l'auteur, puis s'enregistre après rechargement (CA-2)", async ({ page, request }) => {
    // Arrange
    const { code, id, modale } = await ouvrirModification(page, request);
    await modale.getByLabel("Nom", { exact: true }).fill(MODIFICATION.nom);
    await renommerInstallationParAutreSession(request, VF01D.tenant, id, VF01D.autreSession.nom);
    await modale.getByRole("button", { name: "Enregistrer les modifications" }).click();
    const alerte = modale.getByRole("alert");
    await expect(alerte).toContainText(ATTENDUS.titreConflit);
    await expect(alerte).toContainText(ATTENDUS.auteur);
    await verifierConformite(page);
    await modale.getByRole("button", { name: ATTENDUS.recharger }).click();
    await expect(modale.getByRole("status")).toContainText(ATTENDUS.versionCourante);
    await expect(modale.getByLabel("Nom", { exact: true })).toHaveValue(MODIFICATION.nom);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Enregistrer les modifications" }).click();

    // Assert
    await expect(modale).toBeHidden();
    await expect(page.getByRole("row", { name: new RegExp(`^${code} — `) })).toContainText(`${code} — ${MODIFICATION.nom}`);
  });

  test("la fermeture du site termine l'affectation ouverte du prestataire et retire la modification (CA-3, CA-4)", async ({ page, request }) => {
    // Arrange
    const site = valeurUnique(SITE.gabaritCode);
    const prestataire = valeurUnique(VF01D.prestataire.gabaritCode);
    const installation = await creerInstallation(request, VF01D.tenant, site, SITE.nom);
    const partenaire = await creerPartenaire(request, VF01D.tenant, { code: prestataire, nom: VF01D.prestataire.nom, nature: "PRESTATAIRE" });
    await affecterPartenaire(request, VF01D.tenant, partenaire, { installationId: installation, debut: VF01D.affectation.debut });
    await page.goto(CHEMIN);
    await filtrerListe(page, site);
    await page.getByRole("button", { name: `Fermer ${site}` }).click();
    await page.getByRole("dialog").getByLabel("Date de fermeture").fill(VF01D.dateFermeture);

    // Act
    await page.getByRole("dialog").getByRole("button", { name: "Fermer le site" }).click();

    // Assert
    await expect(page.getByRole("dialog")).toBeHidden();
    await expect(page.getByRole("button", { name: `Modifier ${site}` })).toHaveCount(0);
    await page.goto("/administration/partenaires");
    await filtrerListe(page, prestataire);
    await page.getByRole("button", { name: `Affectations de ${prestataire}` }).click();
    const affectations = page.getByRole("region", { name: `Affectations de ${VF01D.prestataire.nom}` });
    await expect(affectations.getByRole("row", { name: new RegExp(`^${site} — `) })).toContainText(VF01D.dateFermeture);
    await expect(affectations.getByRole("button", { name: /^Terminer l'affectation à/ })).toHaveCount(0);
    await verifierConformite(page);
  });
});
