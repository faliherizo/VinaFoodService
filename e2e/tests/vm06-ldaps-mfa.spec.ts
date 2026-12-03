import { expect, test, type Locator, type Page, type Route } from "../src/session";
import { valeurUnique } from "../src/api";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VM02, VM06 } from "../src/donnees";

const { attendus, routes } = VM06;
const PROBLEME = "application/problem+json";

/** Onglet sans session au premier chargement seulement : une connexion réussie peut ensuite ouvrir la session de l'onglet. */
async function sansSession(page: Page): Promise<void> {
  await page.addInitScript(() => {
    if (sessionStorage.getItem("e2e.vm06.vide") === null) {
      sessionStorage.setItem("e2e.vm06.vide", "1");
      sessionStorage.setItem("vinafood.jeton-developpement", "");
    }
  });
}

/** Exigences permanentes de l'état affiché : WCAG 2.2 AA (axe-core), aucun débordement, cibles ≥ 44 px, aucune superposition. */
async function verifierEtat(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

/** Largeur affichée d'un élément, en pixels CSS (0 s'il n'est pas rendu). */
async function largeur(element: Locator): Promise<number> {
  return (await element.boundingBox())?.width ?? 0;
}

/** Problème RFC 9457 rendu par l'API simulée. */
function probleme(route: Route, statut: number, code: string): Promise<void> {
  return route.fulfill({ status: statut, contentType: PROBLEME, body: JSON.stringify({ status: statut, code }) });
}

/** L'organisation de démonstration offre les deux modes (son annuaire réel est inactif). */
async function deuxModes(page: Page): Promise<void> {
  await page.route(routes.modes, (route) => route.fulfill({ json: { locale: true, annuaire: true } }));
}

/**
 * Hors réseau simulé : la connexion locale réelle a lieu (le jeton signé est conservé), mais l'écran reçoit le défi (202) ; la
 * vérification refuse les codes faux (401) et rend le jeton réel au code juste (201).
 */
async function horsReseau(page: Page): Promise<void> {
  let jeton = "";
  await page.route(routes.sessionsLocales, async (route) => {
    const reelle = await route.fetch();
    jeton = ((await reelle.json()) as { jeton: string }).jeton;
    await route.fulfill({ status: 202, json: VM06.defi });
  });
  await page.route(routes.secondFacteur, async (route) => {
    const { code } = route.request().postDataJSON() as { code: string };
    if (code !== VM06.codeJuste) return probleme(route, 401, "identite.second-facteur.code-invalide");
    return route.fulfill({ status: 201, json: { jeton, expireLe: VM06.defi.expireLe } });
  });
}

/** Section de la connexion par mot de passe, remplie avec le compte local de démonstration. */
async function saisirCompte(page: Page, section: string): Promise<Locator> {
  await page.goto(`/connexion?organisation=${VM02.organisation}`);
  const zone = page.getByRole("region", { name: section });
  await zone.getByLabel(VM02.attendus.champIdentifiant, { exact: true }).fill(VM02.compte.identifiant);
  await zone.getByLabel(VM02.attendus.champMotDePasse, { exact: true }).fill(VM02.compte.motDePasse);
  return zone;
}

/** Session réelle du compte local de démonstration (poste dans les plages internes : aucun second facteur), puis l'écran demandé. */
async function seConnecter(page: Page, chemin: string): Promise<void> {
  const zone = await saisirCompte(page, VM02.attendus.sectionLocale);
  await zone.getByRole("button", { name: VM02.attendus.boutonConnexion }).click();
  await expect(page.getByRole("heading", { level: 1, name: VM02.attendus.accueil })).toBeVisible();
  await page.goto(chemin);
}

/** Enrôlement simulé : l'état réel du compte de démonstration ne change pas d'un tir à l'autre (un second facteur actif vaudrait 409). */
async function enrolementSimule(page: Page): Promise<void> {
  await page.route(routes.secondFacteur, (route) => route.fulfill({ json: { estActif: false, codesSecoursRestants: 0 } }));
  await page.route(routes.enrolement, (route) => route.fulfill({ status: 201,
    json: { cle: VM06.enrolement.cle, uri: VM06.enrolement.uri, qr: VM06.enrolement.qr } }));
  await page.route(routes.confirmation, async (route) => {
    const { code } = route.request().postDataJSON() as { code: string };
    if (code !== VM06.codeJuste) return probleme(route, 422, "identite.second-facteur.code-invalide");
    return route.fulfill({ json: { codesSecours: VM06.codesSecours } });
  });
}

test.describe("VM-06 — connexion : choix du mode et second facteur hors réseau", () => {
  test.beforeEach(async ({ page }) => { await sansSession(page); });

  test("les deux modes offerts, le choix du compte est un groupe de boutons radio (CA-1)", async ({ page }) => {
    // Arrange
    await deuxModes(page);
    await page.goto(`/connexion?organisation=${VM02.organisation}`);
    const zone = page.getByRole("region", { name: attendus.sectionDeuxModes });
    const groupe = zone.getByRole("group", { name: attendus.groupeModes });
    await expect(groupe.getByRole("radio", { name: attendus.modeLocal })).toBeChecked();
    await verifierEtat(page);

    // Act
    await groupe.getByRole("radio", { name: attendus.modeAnnuaire }).check();

    // Assert
    await expect(zone.getByRole("button", { name: attendus.boutonAnnuaire })).toBeVisible();
    await verifierEtat(page);
  });

  test("un annuaire injoignable est dit sans désigner de champ (503, CA-6)", async ({ page }) => {
    // Arrange
    await deuxModes(page);
    await page.route(routes.sessionsAnnuaire, (route) => probleme(route, 503, "identite.annuaire.indisponible"));
    const zone = await saisirCompte(page, attendus.sectionDeuxModes);
    await zone.getByRole("radio", { name: attendus.modeAnnuaire }).check();

    // Act
    await zone.getByRole("button", { name: attendus.boutonAnnuaire }).click();

    // Assert
    await expect(zone.getByRole("alert")).toContainText(attendus.annuaireIndisponible);
    await verifierEtat(page);
  });

  test("hors réseau sans second facteur enrôlé, la personne sait quoi faire (403, CA-11)", async ({ page }) => {
    // Arrange
    await page.route(routes.sessionsLocales, (route) => probleme(route, 403, "identite.second-facteur.enrolement-requis"));
    const zone = await saisirCompte(page, VM02.attendus.sectionLocale);

    // Act
    await zone.getByRole("button", { name: VM02.attendus.boutonConnexion }).click();

    // Assert
    await expect(zone.getByRole("alert")).toContainText(attendus.enrolementRequis);
    await verifierEtat(page);
  });

  test("hors réseau, le code est demandé ; un code faux est lié au champ, le bon ouvre la session (CA-7, CA-8)", async ({ page }) => {
    // Arrange
    await horsReseau(page);
    const zone = await saisirCompte(page, VM02.attendus.sectionLocale);
    await zone.getByRole("button", { name: VM02.attendus.boutonConnexion }).click();
    // Le défi remplace la section du mot de passe par sa propre région « Second facteur ».
    const facteur = page.getByRole("region", { name: attendus.regionSecondFacteur });
    await expect(facteur.getByRole("heading", { name: attendus.titreSecondFacteur })).toBeVisible();
    const champ = facteur.getByLabel(attendus.champCode, { exact: true });
    await expect(champ).toBeFocused();
    await expect(champ).toHaveAttribute("autocomplete", "one-time-code");
    await expect(champ).toHaveAttribute("inputmode", "text");
    await expect(champ).toHaveAccessibleDescription(attendus.aideCode);
    await verifierEtat(page);
    await champ.fill(VM06.codeFaux);
    await facteur.getByRole("button", { name: attendus.boutonVerifier }).click();
    await expect(facteur.getByRole("alert")).toContainText(attendus.codeInvalide);
    await expect(champ).toHaveAttribute("aria-invalid", "true");
    await expect(champ).toBeFocused();
    await verifierEtat(page);
    await champ.fill(VM06.codeJuste);

    // Act
    await facteur.getByRole("button", { name: attendus.boutonVerifier }).click();

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VM02.attendus.accueil })).toBeVisible();
    await verifierConformite(page);
  });

  test("un défi expiré ramène au mot de passe avec un message (CA-9)", async ({ page }) => {
    // Arrange
    await page.route(routes.sessionsLocales, (route) => route.fulfill({ status: 202, json: VM06.defi }));
    await page.route(routes.secondFacteur, (route) => probleme(route, 401, "identite.second-facteur.defi-invalide"));
    const zone = await saisirCompte(page, VM02.attendus.sectionLocale);
    await zone.getByRole("button", { name: VM02.attendus.boutonConnexion }).click();
    const facteur = page.getByRole("region", { name: attendus.regionSecondFacteur });
    await facteur.getByLabel(attendus.champCode, { exact: true }).fill(VM06.codeJuste);

    // Act
    await facteur.getByRole("button", { name: attendus.boutonVerifier }).click();

    // Assert
    await expect(zone.getByRole("alert")).toContainText(attendus.defiExpire);
    await expect(zone.getByLabel(VM02.attendus.champOrganisation)).toHaveValue(VM02.organisation);
    await verifierEtat(page);
  });
});

test.describe("VM-06 — enrôlement du second facteur (CA-10)", () => {
  test.beforeEach(async ({ page }) => { await sansSession(page); });

  test("le code QR et la clé lisible sont affichés, puis les codes de secours une seule fois", async ({ page }) => {
    // Arrange
    await enrolementSimule(page);
    await seConnecter(page, "/compte/second-facteur");
    await expect(page.getByRole("heading", { level: 1, name: attendus.titreCompte })).toBeVisible();
    await verifierEtat(page);
    await page.getByLabel(attendus.champMotDePasseCompte, { exact: true }).fill(VM02.compte.motDePasse);
    await page.getByRole("button", { name: attendus.boutonActiver }).click();
    const qr = page.getByRole("img", { name: attendus.codeQr });
    await expect(qr).toBeVisible();
    expect(await largeur(qr)).toBeGreaterThanOrEqual(200);
    await expect(page.getByText(VM06.enrolement.cle, { exact: true })).toBeVisible();
    await verifierEtat(page);
    const champ = page.getByLabel(attendus.champCode, { exact: true });
    await champ.fill(VM06.codeFaux);
    await page.getByRole("button", { name: attendus.boutonConfirmer }).click();
    await expect(page.getByRole("alert")).toContainText(attendus.codeInvalide);
    await expect(champ).toHaveAttribute("aria-invalid", "true");
    await verifierEtat(page);
    await champ.fill(VM06.codeJuste);

    // Act
    await page.getByRole("button", { name: attendus.boutonConfirmer }).click();

    // Assert
    const titre = page.getByRole("heading", { level: 2, name: attendus.titreCodesSecours });
    await expect(titre).toBeFocused();
    await expect(page.getByRole("region", { name: attendus.titreCodesSecours }).getByRole("listitem")).toHaveCount(VM06.codesSecours.length);
    await expect(qr).toHaveCount(0);
    await verifierEtat(page);
  });
});

test.describe("VM-06 — administration de l'annuaire et du second facteur (CA-16)", () => {
  test("la modale des paramètres refuse ldap:// sous le champ, sans jamais proposer le secret (CA-3, CA-13)", async ({ page }) => {
    // Arrange
    await page.goto("/administration/annuaire");
    await expect(page.getByRole("heading", { level: 1, name: attendus.titreAdministration })).toBeVisible();
    await verifierEtat(page);
    await page.getByRole("button", { name: attendus.modifierParametres }).click();
    const modale = page.getByRole("dialog", { name: attendus.modaleParametres });
    await verifierConformite(page);
    const url = modale.getByLabel(attendus.champUrl);
    await url.fill(VM06.annuaire.urlNonChiffree);

    // Act
    await modale.getByRole("button", { name: attendus.enregistrerParametres }).click();

    // Assert
    await expect(modale.getByText(attendus.urlNonChiffree)).toBeVisible();
    await expect(url).toHaveAttribute("aria-invalid", "true");
    await expect(modale.getByLabel(/secret/i)).toHaveCount(0);
    await verifierConformite(page);
  });

  test("une correspondance groupe → rôle s'ajoute puis se retire après confirmation (CA-5)", async ({ page }) => {
    // Arrange
    const groupe = valeurUnique(VM06.annuaire.gabaritGroupe);
    await page.goto("/administration/annuaire");
    await page.getByRole("button", { name: attendus.ajouterCorrespondance }).click();
    const modale = page.getByRole("dialog", { name: attendus.modaleCorrespondance });
    await verifierConformite(page);
    await modale.getByLabel(attendus.champGroupe).fill(groupe);
    await modale.getByLabel(attendus.champRole).selectOption({ index: 1 });
    await modale.getByRole("button", { name: attendus.enregistrerCorrespondance }).click();
    await expect(page.getByRole("cell", { name: groupe, exact: true })).toBeVisible();
    await verifierEtat(page);
    await page.getByRole("button", { name: `${attendus.retirerCorrespondance} ${groupe}` }).click();
    await verifierConformite(page);

    // Act
    await page.getByRole("dialog").getByRole("button", { name: attendus.retirerCorrespondance, exact: true }).click();

    // Assert
    await expect(page.getByRole("cell", { name: groupe, exact: true })).toHaveCount(0);
    await verifierEtat(page);
  });

  test("une plage interne s'ajoute, un doublon est refusé (409), puis elle se retire (CA-7)", async ({ page }) => {
    // Arrange
    const plage = valeurUnique(VM06.annuaire.gabaritPlage);
    await page.goto("/administration/annuaire");
    const ajouter = async (): Promise<Locator> => {
      await page.getByRole("button", { name: attendus.ajouterPlage }).click();
      const modale = page.getByRole("dialog", { name: attendus.modalePlage });
      await modale.getByLabel(attendus.champPlage).fill(plage);
      await modale.getByLabel(attendus.champLibelle).fill(VM06.annuaire.libellePlage);
      await modale.getByRole("button", { name: attendus.enregistrerPlage }).click();
      return modale;
    };
    await ajouter();
    await expect(page.getByRole("cell", { name: plage, exact: true })).toBeVisible();
    const doublon = await ajouter();
    await expect(doublon.getByRole("alert")).toContainText(attendus.plageExistante);
    await verifierConformite(page);
    await doublon.getByRole("button", { name: attendus.fermer }).click();
    await page.getByRole("button", { name: `${attendus.retirerPlage} ${plage}` }).click();

    // Act
    await page.getByRole("dialog").getByRole("button", { name: attendus.retirerPlage, exact: true }).click();

    // Assert
    await expect(page.getByRole("cell", { name: plage, exact: true })).toHaveCount(0);
    await verifierEtat(page);
  });
});
