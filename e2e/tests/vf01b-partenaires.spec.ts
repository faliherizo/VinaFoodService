import { expect, test, type Page } from "../src/session";
import { affecterPartenaire, creerInstallation, creerPartenaire, valeurUnique } from "../src/api";
import { filtrerListe } from "../src/listes";
import { verifierConformite } from "../src/conformite";
import { VF01B } from "../src/donnees";

const { prestataire: PRESTATAIRE, fournisseur: FOURNISSEUR, site: SITE, affectation: AFFECTATION, attendus: ATTENDUS } = VF01B;
const CHEMIN = "/administration/partenaires";

/** Ouvre les affectations du prestataire `code` (liste filtrée au besoin) et renvoie leur région. */
async function ouvrirAffectations(page: Page, code: string, nom: string) {
  await page.goto(CHEMIN);
  await filtrerListe(page, code);
  await page.getByRole("button", { name: `Affectations de ${code}` }).click();
  return page.getByRole("region", { name: `Affectations de ${nom}` });
}

/** Saisit une affectation au site dans la modale, sans la soumettre. */
async function saisirAffectation(page: Page, site: string, debut: string) {
  await page.getByRole("button", { name: "Affecter à un site" }).click();
  const modale = page.getByRole("dialog");
  await modale.getByLabel("Site", { exact: true }).selectOption({ label: `${site} — ${SITE.nom}` });
  await modale.getByLabel("Premier jour").fill(debut);
  return modale;
}

/** VF-01b — organisations partenaires et affectations aux sites, chaque état contrôlé par axe-core. */
test.describe("VF-01b — organisations partenaires", () => {
  test("un fournisseur inscrit dans la modale est listé avec son numéro externe (CA-1)", async ({ page }) => {
    // Arrange
    const code = valeurUnique(FOURNISSEUR.gabaritCode);
    await page.goto(CHEMIN);
    await page.getByRole("button", { name: /^Fournisseurs/ }).click();
    await page.getByRole("button", { name: "Nouvelle organisation" }).click();
    const modale = page.getByRole("dialog");
    await expect(modale.getByLabel("Nature")).toHaveValue("FOURNISSEUR");
    await modale.getByLabel("Code", { exact: true }).fill(code);
    await modale.getByLabel("Nom", { exact: true }).fill(FOURNISSEUR.nom);
    await modale.getByLabel("Numéro externe (facultatif)").fill(FOURNISSEUR.numeroExterne);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: "Inscrire l'organisation" }).click();

    // Assert
    await expect(modale).toBeHidden();
    await filtrerListe(page, code);
    await expect(page.getByRole("row", { name: new RegExp(`^${code} — `) })).toContainText(`Numéro externe : ${FOURNISSEUR.numeroExterne}`);
    await verifierConformite(page);
  });

  test("un prestataire est affecté à un site, puis son affectation est terminée (CA-2, CA-4, CA-5)", async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(PRESTATAIRE.gabaritCode);
    const site = valeurUnique(SITE.gabaritCode);
    await creerPartenaire(request, VF01B.tenant, { code, nom: PRESTATAIRE.nom, nature: "PRESTATAIRE" });
    await creerInstallation(request, VF01B.tenant, site, SITE.nom);
    const affectations = await ouvrirAffectations(page, code, PRESTATAIRE.nom);
    await expect(affectations).toContainText(ATTENDUS.aucuneAffectation);
    await verifierConformite(page);
    await page.getByRole("button", { name: "Affecter à un site" }).click();
    await page.getByRole("dialog").getByRole("button", { name: "Affecter au site" }).click();
    await expect(page.getByRole("dialog").getByLabel("Site", { exact: true })).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await page.getByRole("dialog").getByRole("button", { name: "Fermer", exact: true }).click();
    const modale = await saisirAffectation(page, site, AFFECTATION.debut);
    await verifierConformite(page);
    await modale.getByRole("button", { name: "Affecter au site" }).click();
    await expect(affectations.getByRole("row", { name: new RegExp(`^${site} — `) })).toContainText(ATTENDUS.aVenir);
    await affectations.getByRole("button", { name: `Terminer l'affectation à ${site} — ${SITE.nom} du ${AFFECTATION.debut}` }).click();
    await page.getByRole("dialog").getByLabel("Date de fin").fill(AFFECTATION.fin);
    await verifierConformite(page);

    // Act
    await page.getByRole("dialog").getByRole("button", { name: "Terminer l'affectation" }).click();

    // Assert
    await expect(affectations.getByRole("row", { name: new RegExp(`^${site} — `) })).toContainText(AFFECTATION.fin);
    await expect(affectations.getByRole("button", { name: /^Terminer l'affectation à/ })).toHaveCount(0);
    await verifierConformite(page);
  });

  test("une affectation qui en chevauche une autre est refusée avec un message qui dit quoi corriger (CA-3)", async ({ page, request }) => {
    // Arrange
    const code = valeurUnique(PRESTATAIRE.gabaritCode);
    const site = valeurUnique(SITE.gabaritCode);
    const partenaire = await creerPartenaire(request, VF01B.tenant, { code, nom: PRESTATAIRE.nom, nature: "PRESTATAIRE" });
    const installation = await creerInstallation(request, VF01B.tenant, site, SITE.nom);
    await affecterPartenaire(request, VF01B.tenant, partenaire, { installationId: installation, debut: AFFECTATION.debut });
    await ouvrirAffectations(page, code, PRESTATAIRE.nom);
    const modale = await saisirAffectation(page, site, AFFECTATION.debutChevauchant);

    // Act
    await modale.getByRole("button", { name: "Affecter au site" }).click();

    // Assert
    await expect(modale.getByRole("alert")).toContainText(ATTENDUS.chevauchement);
    await verifierConformite(page);
  });
});
