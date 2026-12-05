import type { Locator, Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { titreVf04, VF04 } from "../src/donnees";

const BOTTIN = "/planification/recettes";
const POULET = `${BOTTIN}/${VF04.pouletId}`;
const POUDING = `${BOTTIN}/${VF04.poudingId}`;
const BROUILLON = `${POUDING}/brouillon`;
const L = VF04.libelles;
const T = VF04.titres;
const X = VF04.textes;

/** Contrôle la page entière : axe-core, débordement horizontal, cibles et superposition. */
async function controlerPage(page: Page): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page);
}

/** Contrôle la modale ouverte (axe-core, débordement, cibles, superposition), puis la referme sans rien enregistrer. */
async function controlerPuisFermer(page: Page, modale: Locator): Promise<void> {
  await expect(modale).toBeVisible();
  await verifierConformite(page);
  await verifierSansSuperposition(page, "dialog[open]");
  await modale.getByRole("button", { name: L.fermer }).click();
  await expect(modale).toBeHidden();
}

/** Commandes contrôlées au survol et au focus clavier, par écran : le contraste de chaque état est calculé par axe-core. */
const COMMANDES: readonly { readonly ecran: string; readonly chemin: string; readonly nom: string; readonly role: "button" | "link" }[] = [
  { ecran: "bottin", chemin: BOTTIN, nom: L.nouvelleRecette, role: "button" },
  { ecran: "bottin", chemin: BOTTIN, nom: L.rechercher, role: "button" },
  { ecran: "fiche", chemin: POUDING, nom: L.activerBrouillon, role: "button" },
  { ecran: "fiche", chemin: POUDING, nom: L.modifierBrouillon, role: "link" },
  { ecran: "fiche", chemin: POUDING, nom: L.mettreALEchelle, role: "button" },
  { ecran: "brouillon", chemin: BROUILLON, nom: L.enregistrerBrouillon, role: "button" },
  { ecran: "brouillon", chemin: BROUILLON, nom: L.retirerEtape1, role: "button" },
];

/**
 * VF-04 — bottin de recettes : le bottin, ses filtres, la création refusée d'un doublon, la fiche mise à l'échelle, une version
 * remplacée, la modale d'activation et le brouillon refusé sont contrôlés à chaque largeur de référence (un projet Playwright par
 * largeur). Rien n'est écrit : le jeu de démonstration reste intact d'un tir à l'autre. Libellés et données viennent de
 * `donnees/vf04-recettes.json`.
 */
test.describe("VF-04 — bottin de recettes", () => {
  test("le bottin liste les mets avec leur version, leurs allergènes et leur état écrit (EF-01)", async ({ page }) => {
    // Act
    await page.goto(BOTTIN);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: T.bottin })).toBeVisible();
    await expect(page.getByRole("link", { name: VF04.poulet })).toBeVisible();
    await expect(page.getByRole("link", { name: VF04.pouding })).toBeVisible();
    await expect(page.getByRole("link", { name: VF04.crepes })).toBeVisible();
    await controlerPage(page);
  });

  for (const commande of COMMANDES) {
    test(`${commande.ecran} : « ${commande.nom} » reste conforme au survol`, async ({ page }) => {
      // Arrange
      await page.goto(commande.chemin);
      const cible = page.getByRole(commande.role, { name: commande.nom, exact: true });
      await expect(cible).toBeVisible();

      // Act
      await cible.hover();

      // Assert
      await verifierConformite(page);
    });

    test(`${commande.ecran} : « ${commande.nom} » reste conforme au focus clavier`, async ({ page }) => {
      // Arrange
      await page.goto(commande.chemin);
      const cible = page.getByRole(commande.role, { name: commande.nom, exact: true });
      await expect(cible).toBeVisible();

      // Act — les filtres du bottin sont remontés à l'arrivée des listes de choix (clé du formulaire) : sous charge, un focus donné
      // avant elles est perdu ; il est redonné jusqu'à ce que le formulaire soit stable.
      await expect(async () => {
        await cible.focus();
        await expect(cible).toBeFocused({ timeout: 1_000 });
      }).toPass();

      // Assert
      await expect(cible).toBeFocused();
      await verifierConformite(page);
    });
  }

  test("le filtre par type de plat s'applique et s'écrit dans l'adresse (EF-01)", async ({ page }) => {
    // Arrange
    await page.goto(BOTTIN);
    await page.getByLabel(L.typePlatFiltre, { exact: true }).selectOption({ label: VF04.typePlat });

    // Act
    await page.getByRole("button", { name: L.rechercher }).click();

    // Assert
    await expect(page).toHaveURL(/typePlatId=/);
    await expect(page.getByRole("link", { name: VF04.poulet })).toBeVisible();
    await controlerPage(page);
  });

  test("l'allergène exclu retire les mets qui le contiennent (EF-01)", async ({ page }) => {
    // Arrange
    await page.goto(BOTTIN);
    await page.getByLabel(L.allergeneExclu).selectOption({ label: VF04.allergeneExclu });

    // Act
    await page.getByRole("button", { name: L.rechercher }).click();

    // Assert
    await expect(page).toHaveURL(/allergeneExcluId=/);
    await expect(page.getByRole("link", { name: VF04.poulet })).toBeHidden();
    await controlerPage(page);
  });

  test("un mets déjà existant est refusé et la recette existante est proposée (EF-01)", async ({ page }) => {
    // Arrange
    await page.goto(BOTTIN);
    await page.getByRole("button", { name: L.nouvelleRecette }).click();
    const modale = page.getByRole("dialog", { name: L.nouvelleRecette });
    await modale.getByLabel(L.nom).fill(VF04.poulet);
    await modale.getByLabel(L.typePlatCreation).selectOption({ label: VF04.typePlat });
    await modale.getByLabel(L.portionsBase).fill(VF04.portionsDoublon);

    // Act
    await modale.getByRole("button", { name: L.creer }).click();

    // Assert
    await expect(modale.getByText(X.doublon)).toBeVisible();
    await expect(modale.getByRole("link", { name: L.ouvrirExistante })).toBeVisible();
    await controlerPuisFermer(page, modale);
  });

  test("la fiche mise à l'échelle à 148 portions affiche le facteur et les quantités recalculées (EF-05)", async ({ page }) => {
    // Arrange
    await page.goto(POULET);
    await page.getByLabel(L.portionsAProduire).fill(String(VF04.portions));

    // Act
    await page.getByRole("button", { name: L.mettreALEchelle }).click();

    // Assert
    await expect(page.getByRole("status").filter({ hasText: X.annonce })).toBeVisible();
    await expect(page.getByText(X.facteur)).toBeVisible();
    const tableau = page.getByRole("table", { name: X.legende });
    await expect(tableau).toBeVisible();
    await expect(tableau).toContainText(VF04.quantitesA148.poulet);
    await expect(tableau).toContainText(VF04.quantitesA148.lait);
    await expect(tableau).toContainText(VF04.quantitesA148.farine);
    const allergenes = page.getByRole("region", { name: L.allergenesCalcules });
    await expect(allergenes).toContainText(VF04.allergenes.lait);
    await expect(allergenes).toContainText(VF04.allergenes.ble);
    await expect(allergenes).toContainText(VF04.allergenes.gluten);
    await controlerPage(page);
  });

  test("une version remplacée s'affiche en lecture seule, sans commande (EF-01)", async ({ page }) => {
    // Act
    await page.goto(`${POULET}?version=${String(VF04.versionRemplacee)}`);

    // Assert
    await expect(page.getByRole("note")).toContainText(X.lectureSeule);
    await expect(page.getByRole("link", { name: L.voirActive })).toBeVisible();
    await expect(page.getByRole("group", { name: L.commandes })).toHaveCount(0);
    await controlerPage(page);
  });

  test("la modale d'activation nomme la version qui sera remplacée (EF-01)", async ({ page }) => {
    // Arrange
    await page.goto(POUDING);

    // Act
    await page.getByRole("button", { name: L.activerBrouillon }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: titreVf04(T.activation, VF04.versionBrouillonPouding) });
    await expect(modale.getByRole("button", { name: titreVf04(T.activation, VF04.versionBrouillonPouding) })).toBeVisible();
    await controlerPuisFermer(page, modale);
  });

  test("le brouillon prérempli est conforme (EF-03, EF-04, EF-06)", async ({ page }) => {
    // Act
    await page.goto(BROUILLON);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: T.brouillon })).toBeVisible();
    await expect(page.getByLabel(L.portionsBase)).not.toHaveValue("");
    await controlerPage(page);
  });

  test("le brouillon refusé résume les erreurs et les affiche près du champ, sans rien enregistrer (EF-03)", async ({ page }) => {
    // Arrange
    await page.goto(BROUILLON);
    await page.getByLabel(L.portionsBase).fill("");

    // Act
    await page.getByRole("button", { name: L.enregistrerBrouillon }).click();

    // Assert
    const resume = page.getByRole("alert").filter({ hasText: X.resumeErreurs });
    await expect(resume).toBeVisible();
    await expect(resume).toContainText(X.portionsInvalides);
    await expect(page.getByLabel(L.portionsBase)).toHaveAttribute("aria-invalid", "true");
    await controlerPage(page);
  });
});
