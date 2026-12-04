import { expect, test, type APIRequestContext, type Page } from "../src/session";
import {
  affecterPartenaire, creerPartenaire, inscrireAvecRole, jetonSujet, rattacherOrganisation, valeurUnique,
} from "../src/api";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { dateDansJours, VF03B } from "../src/donnees";

const ECRAN = "/approvisionnement/prix";
const L = VF03B.libelles;

interface Profil {
  readonly role: { readonly gabaritCode: string; readonly nom: string; readonly permissions: readonly string[] };
  readonly gabaritSujet: string;
  readonly nomAffiche: string;
}

/** Inscrit un utilisateur au rôle du jeu, valant sur tout le tenant, et le rattache à l'organisation donnée (Arrange par l'API). */
async function inscrireRattache(request: APIRequestContext, profil: Profil, organisation: string): Promise<string> {
  const sujet = valeurUnique(profil.gabaritSujet);
  const id = await inscrireAvecRole(request, VF03B.tenant, { sujet, nomAffiche: `${profil.nomAffiche} ${sujet}`,
    role: { code: valeurUnique(profil.role.gabaritCode), nom: profil.role.nom, permissions: profil.role.permissions } });
  await rattacherOrganisation(request, VF03B.tenant, id, organisation);
  return sujet;
}

/** Un prestataire neuf qui dessert le camp de démonstration, desservi lui-même par le contrat de démonstration. */
async function prestataireDuCamp(request: APIRequestContext): Promise<string> {
  const { prestataire, debutAffectation } = VF03B.chefDeSite;
  const id = await creerPartenaire(request, VF03B.tenant, { code: valeurUnique(prestataire.gabaritCode), nom: prestataire.nom,
    nature: "PRESTATAIRE" });
  await affecterPartenaire(request, VF03B.tenant, id, { installationId: VF03B.campId, debut: debutAffectation });
  return id;
}

/** Ouvre l'écran avec le jeton de l'utilisateur : son périmètre est résolu par le serveur à chaque requête. */
async function ouvrirEnTantQue(page: Page, sujet: string): Promise<void> {
  await page.addInitScript((jeton) => { sessionStorage.setItem("vinafood.jeton-developpement", jeton); }, jetonSujet(VF03B.tenant, sujet));
  await page.goto(ECRAN);
}

async function controlerPage(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

/**
 * VF-03b — périmètre de la tarification (ADR 0139) : le fournisseur rattaché charge ses listes, sans contrats ni seuil ; le chef de
 * site d'un prestataire lit les prix et contrats de son site, sans charger ni écrire, même avec `tarification.ecrire`. Chaque état
 * est contrôlé à chaque largeur de référence. Données : `donnees/vf03b-portee-tarification.json`.
 */
test.describe("VF-03b — portée de la tarification", () => {
  test("le fournisseur voit ses listes et sa carte de chargement, sans contrats ni modification du seuil (EF-09, CA-12)",
    async ({ page, request }) => {
      // Arrange
      const sujet = await inscrireRattache(request, VF03B.fournisseur, VF03B.fournisseurId);

      // Act
      await ouvrirEnTantQue(page, sujet);

      // Assert
      await expect(page.getByText(VF03B.textes.perimetreFournisseur)).toBeVisible();
      await expect(page.getByRole("tab", { name: VF03B.onglets.listes })).toBeVisible();
      await expect(page.getByRole("tab", { name: VF03B.onglets.contrats })).toHaveCount(0);
      await expect(page.getByRole("button", { name: L.modifierSeuil })).toHaveCount(0);
      await expect(page.getByLabel(L.fournisseur)).toHaveValue(VF03B.fournisseurId);
      await controlerPage(page);
    });

  test("le fournisseur charge une liste pour lui-même, et son rapport de contrôle est annoncé (EF-09, CA-5)", async ({ page, request }) => {
    // Arrange
    const sujet = await inscrireRattache(request, VF03B.fournisseur, VF03B.fournisseurId);
    await ouvrirEnTantQue(page, sujet);
    await expect(page.getByLabel(L.fournisseur)).toHaveValue(VF03B.fournisseurId);
    await page.getByLabel(L.enVigueurLe).fill(dateDansJours(VF03B.joursAvantVigueur));
    await page.getByLabel(L.fichier).setInputFiles({ name: VF03B.fichierRejete.nom, mimeType: "text/csv",
      buffer: Buffer.from(VF03B.fichierRejete.contenu, "utf8") });

    // Act
    await page.getByRole("button", { name: L.charger }).click();

    // Assert
    await expect(page.getByRole("status").filter({ hasText: VF03B.textes.listeRejetee })).toBeVisible();
    await controlerPage(page);
  });

  test("le chef de site lit les contrats de son site, sans chargement ni nouveau contrat (EF-52, CA-12)", async ({ page, request }) => {
    // Arrange
    const sujet = await inscrireRattache(request, VF03B.chefDeSite, await prestataireDuCamp(request));
    await ouvrirEnTantQue(page, sujet);
    await expect(page.getByText(VF03B.textes.perimetreSites)).toBeVisible();

    // Act
    await page.getByRole("tab", { name: VF03B.onglets.contrats }).click();

    // Assert
    await expect(page.getByText(VF03B.numeroContrat)).toBeVisible();
    await expect(page.getByRole("button", { name: L.nouveauContrat })).toHaveCount(0);
    await expect(page.getByRole("button", { name: L.charger })).toHaveCount(0);
    await expect(page.getByRole("button", { name: L.modifierSeuil })).toHaveCount(0);
    await controlerPage(page);
  });
});
