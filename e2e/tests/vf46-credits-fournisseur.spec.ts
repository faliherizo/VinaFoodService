import { expect, test, type APIRequestContext, type Page } from "../src/session";
import { inscrireAvecRole, jetonSujet, rattacherOrganisation, valeurUnique } from "../src/api";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF46 } from "../src/donnees";

const L = VF46.libelles;

/** Inscrit un fournisseur au rôle du jeu et le rattache à Distribution Nord : sa portée est résolue par le serveur (Arrange par l'API). */
async function inscrireFournisseur(request: APIRequestContext): Promise<string> {
  const { role, gabaritSujet, nomAffiche } = VF46.fournisseur;
  const sujet = valeurUnique(gabaritSujet);
  const id = await inscrireAvecRole(request, VF46.tenant, { sujet, nomAffiche: `${nomAffiche} ${sujet}`,
    role: { code: valeurUnique(role.gabaritCode), nom: role.nom, permissions: role.permissions } });
  await rattacherOrganisation(request, VF46.tenant, id, VF46.fournisseurId);
  return sujet;
}

async function ouvrirEnTantQue(page: Page, sujet: string): Promise<void> {
  await page.addInitScript((jeton) => { sessionStorage.setItem("vinafood.jeton-developpement", jeton); }, jetonSujet(VF46.tenant, sujet));
  await page.goto(VF46.chemin);
}

/**
 * VF-46 — mes crédits et charges (EF-43, ADR 0174) : le fournisseur rattaché voit la demande émise à son nom, l'ouvre en lecture et
 * ne peut la refuser sans motif. Chaque état (liste, détail, refus avec erreur) est contrôlé à chaque largeur de référence. Rien n'est
 * écrit : la demande de démonstration reste émise pour les autres specs. Données : `donnees/vf46-credits-fournisseur.json`.
 */
test.describe("VF-46 — réponse du fournisseur par le portail", () => {
  test("le fournisseur rattaché voit sa demande émise et peut l'accepter ou la refuser (EF-43)", async ({ page, request }) => {
    // Arrange
    const sujet = await inscrireFournisseur(request);

    // Act
    await ouvrirEnTantQue(page, sujet);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: L.titre, exact: true })).toBeVisible();
    await expect(page.getByRole("button", { name: L.accepter, exact: true })).toBeEnabled();
    await expect(page.getByRole("button", { name: L.refuser, exact: true })).toBeEnabled();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("le détail de la demande s'ouvre en lecture seule (EF-43)", async ({ page, request }) => {
    // Arrange
    await ouvrirEnTantQue(page, await inscrireFournisseur(request));

    // Act
    await page.getByRole("button", { name: L.ouvrir, exact: true }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: L.titreDemande });
    await expect(modale).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
    await modale.getByRole("button", { name: L.fermer, exact: true }).click();
    await expect(modale).toBeHidden();
  });

  test("un refus sans motif est retenu et dit quoi corriger ; rien n'est envoyé (EF-43)", async ({ page, request }) => {
    // Arrange
    await ouvrirEnTantQue(page, await inscrireFournisseur(request));
    await page.getByRole("button", { name: L.refuser, exact: true }).click();
    const modale = page.getByRole("dialog", { name: L.titreRefus });
    await expect(modale.getByLabel(L.motif, { exact: true })).toBeVisible();
    await verifierConformite(page);
    let reponseEnvoyee = false;
    page.on("request", (requete) => { if (requete.url().endsWith("/reponse")) reponseEnvoyee = true; });

    // Act
    await modale.locator("form").getByRole("button", { name: L.refuser, exact: true }).click();

    // Assert
    await expect(modale.getByText(VF46.textes.motifRequis)).toBeVisible();
    await expect(modale.getByLabel(L.motif, { exact: true })).toHaveAttribute("aria-invalid", "true");
    expect(reponseEnvoyee).toBe(false);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
    await modale.getByRole("button", { name: L.fermer, exact: true }).click();
    await expect(page.getByRole("button", { name: L.accepter, exact: true })).toBeEnabled();
  });
});
