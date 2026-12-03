import { expect, test, type Locator, type Page } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VM02 } from "../src/donnees";

const { attendus } = VM02;
const REINITIALISATION = `/connexion/reinitialisation?organisation=${VM02.organisation}#jeton=${VM02.jetonBidon}`;

/** Onglet sans session au premier chargement seulement : une connexion réussie peut ensuite ouvrir la session de l'onglet. */
async function sansSession(page: Page): Promise<void> {
  await page.addInitScript(() => {
    if (sessionStorage.getItem("e2e.vm02.vide") === null) {
      sessionStorage.setItem("e2e.vm02.vide", "1");
      sessionStorage.setItem("vinafood.jeton-developpement", "");
    }
  });
}

/** Exigences permanentes de l'état affiché : WCAG 2.2 AA (axe-core), aucun débordement, cibles ≥ 44 px, aucune superposition. */
async function verifierEtat(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

/** Section « Compte local » de la page de connexion, remplie avec ces identifiants. */
async function saisirCompteLocal(page: Page, identifiant: string, motDePasse: string): Promise<Locator> {
  await page.goto("/connexion");
  const section = page.getByRole("region", { name: attendus.sectionLocale });
  await section.getByLabel(attendus.champOrganisation).fill(VM02.organisation);
  await section.getByLabel(attendus.champIdentifiant, { exact: true }).fill(identifiant);
  await section.getByLabel(attendus.champMotDePasse, { exact: true }).fill(motDePasse);
  return section;
}

/** Saisit le nouveau mot de passe et sa confirmation sur la page atteinte par le lien. */
async function saisirNouveauMotDePasse(page: Page, motDePasse: string): Promise<void> {
  await page.goto(REINITIALISATION);
  await page.getByLabel(attendus.champNouveau, { exact: true }).fill(motDePasse);
  await page.getByLabel(attendus.champConfirmation, { exact: true }).fill(motDePasse);
}

test.describe("VM-02 — connexion par compte local, mot de passe oublié, nouveau mot de passe", () => {
  test.beforeEach(async ({ page }) => { await sansSession(page); });

  test("le formulaire du nouveau mot de passe annonce les règles avant la saisie (CA-9, DV-4.6)", async ({ page }) => {
    // Act
    await page.goto(REINITIALISATION);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: attendus.titreReinitialisation })).toBeVisible();
    const champ = page.getByLabel(attendus.champNouveau, { exact: true });
    await expect(champ).toHaveAccessibleDescription(new RegExp(`^${attendus.regles}`));
    await expect(champ).toHaveAttribute("autocomplete", "new-password");
    await verifierEtat(page);
  });

  test("des règles non respectées sont dites sous le champ, qui reçoit le focus (CA-4, WCAG 3.3.1)", async ({ page }) => {
    // Arrange — un lien valide part par courriel et reste hors de portée d'un essai : la réponse 400 de l'API est simulée, au
    // format RFC 9457 qu'elle rend, chaque règle non respectée nommée sur le champ motDePasse.
    await page.route(VM02.routeDefinition, (route) => route.fulfill({ status: 400, contentType: "application/problem+json",
      body: JSON.stringify({ status: 400, code: "commun.validation.invalide", erreurs: VM02.reglesNonRespectees.erreurs }) }));
    await saisirNouveauMotDePasse(page, VM02.reglesNonRespectees.saisie);

    // Act
    await page.getByRole("button", { name: attendus.boutonDefinition }).click();

    // Assert
    await expect(page.getByRole("alert")).toContainText(attendus.nonConforme);
    const champ = page.getByLabel(attendus.champNouveau, { exact: true });
    await expect(champ).toHaveAttribute("aria-invalid", "true");
    await expect(champ).toBeFocused();
    await expect(champ).toHaveAccessibleDescription(new RegExp(VM02.reglesNonRespectees.messages.join(".*")));
    await verifierEtat(page);
  });

  test("un lien inconnu est refusé (422) avec la demande d'un nouveau lien (CA-6)", async ({ page }) => {
    // Arrange
    await saisirNouveauMotDePasse(page, VM02.motDePasseConforme);

    // Act
    await page.getByRole("button", { name: attendus.boutonDefinition }).click();

    // Assert
    const alerte = page.getByRole("alert");
    await expect(alerte).toContainText(attendus.lienInvalide);
    await expect(alerte.getByRole("link", { name: attendus.nouveauLien }))
      .toHaveAttribute("href", `/connexion/mot-de-passe-oublie?organisation=${VM02.organisation}`);
    await verifierEtat(page);
  });

  test("le mot de passe défini, la personne est menée à la connexion (CA-4)", async ({ page }) => {
    // Arrange — même contrainte : le succès (204) d'un lien valide est simulé, le jeton n'étant connu que du destinataire du courriel.
    await page.route(VM02.routeDefinition, (route) => route.fulfill({ status: 204 }));
    await saisirNouveauMotDePasse(page, VM02.motDePasseConforme);

    // Act
    await page.getByRole("button", { name: attendus.boutonDefinition }).click();

    // Assert
    await expect(page.getByRole("status").filter({ hasText: attendus.succes })).toBeVisible();
    await expect(page.getByRole("link", { name: attendus.allerConnexion }))
      .toHaveAttribute("href", `/connexion?organisation=${VM02.organisation}`);
    await expect(page.getByLabel(attendus.champNouveau, { exact: true })).toHaveCount(0);
    await verifierEtat(page);
  });

  test("« mot de passe oublié » confirme d'un message neutre (202), compte connu ou non (CA-5)", async ({ page }) => {
    // Arrange
    await page.goto(`/connexion/mot-de-passe-oublie?organisation=${VM02.organisation}`);
    await expect(page.getByRole("heading", { level: 1, name: attendus.titreOublie })).toBeVisible();
    await page.getByLabel(attendus.champIdentifiant, { exact: true }).fill(VM02.identifiantInexistant);

    // Act
    await page.getByRole("button", { name: attendus.boutonOublie }).click();

    // Assert
    await expect(page.getByRole("status").filter({ hasText: attendus.envoye })).toBeVisible();
    await verifierEtat(page);
  });

  test("un identifiant inexistant reçoit le refus unique (401), sans session (CA-2)", async ({ page }) => {
    // Arrange — jamais le compte de démonstration avec un mauvais mot de passe : l'échec lui imposerait un délai progressif.
    const section = await saisirCompteLocal(page, VM02.identifiantInexistant, VM02.compte.motDePasse);

    // Act
    await section.getByRole("button", { name: attendus.boutonConnexion }).click();

    // Assert
    await expect(section.getByRole("alert")).toContainText(attendus.refus);
    await expect(page.getByRole("heading", { level: 1, name: attendus.titreConnexion })).toBeVisible();
    await verifierEtat(page);
  });

  test("le compte local de démonstration ouvre sa session, puis la déconnexion la ferme côté serveur (CA-1, C2)", async ({ page }) => {
    // Arrange
    const section = await saisirCompteLocal(page, VM02.compte.identifiant, VM02.compte.motDePasse);
    await verifierEtat(page);
    await section.getByRole("button", { name: attendus.boutonConnexion }).click();
    await expect(page.getByRole("heading", { level: 1, name: attendus.accueil })).toBeVisible();
    await verifierConformite(page);
    const deconnexion = page.waitForResponse((reponse) => reponse.url().endsWith("/api/v1/connexion/locale/deconnexion"));

    // Act
    await page.getByRole("button", { name: attendus.deconnexion }).click();

    // Assert
    expect((await deconnexion).status()).toBe(204);
    await expect(page.getByRole("status").filter({ hasText: attendus.deconnectee })).toBeVisible();
    await verifierEtat(page);
  });
});
