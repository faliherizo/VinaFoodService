import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF48 } from "../src/donnees";

/** Refus d'un forfait tel que le serveur le rend (ADR 0176), sans rien enregistrer : le paramètre du tenant reste intact. */
async function refuserLeForfait(page: Page): Promise<void> {
  await page.route(VF48.routeImputation, (route) => route.request().method() === "PUT"
    ? route.fulfill({ status: 400, contentType: "application/problem+json", body: JSON.stringify({ status: 400,
      code: "commun.validation.invalide", erreurs: [{ champ: "forfaits[0].montantParPersonne",
        code: "traiteur.imputation.forfait-invalide" }] }) })
    : route.fallback());
}

/** Une demande servie et son coût, simulés : le tir ne sert aucune demande réelle et reste rejouable à chaque largeur. */
async function simulerUneDemandeServie(page: Page): Promise<void> {
  const resume = { id: VF48.demandeServie, typeTraiteurId: VF48.demandeServie, date: "2026-12-10", heure: "12:00", personnes: 12, demandeur: null,
    etat: "SERVIE", demandeeLe: "2026-12-01T14:00:00Z", avisCourriel: false };
  await page.route(VF48.routeDemandesSite, (route) => route.fulfill({ json: { elements: [resume], page: 1, taille: 10, total: 1 } }));
  await page.route(VF48.routeDetail, (route) => route.fulfill({ json: { ...resume, siteId: VF48.cheminExamen.split("=")[1],
    lieu: VF48.lieuFictif, proposition: [], historique: [{ etat: "SERVIE", le: "2026-12-10T15:00:00Z" }],
    coutService: { reference: VF48.referenceFictive, categorie: "CONSOMMATION", etabliLe: "2026-12-10T15:00:00Z",
      valeurSorties: 9, forfaitParPersonne: 2.5, personnes: 12, montant: 39 } } }));
}

/**
 * VF-48 — imputation des services de traiteur servis (ADR 0176) : l'onglet « Imputation au budget » des paramètres, au repos et
 * en erreur, puis le coût d'un service servi, sont contrôlés (axe-core, débordement, cibles, superposition) à chaque largeur de
 * référence. Aucune écriture : l'enregistrement est refusé par une réponse simulée et la demande servie est simulée.
 */
test.describe("VF-48 — imputation des services de traiteur", () => {
  test("l'onglet d'imputation nomme la catégorie et un forfait par type, puis l'erreur d'un forfait", async ({ page }) => {
    // Arrange
    await refuserLeForfait(page);
    await page.goto(VF48.cheminExamen);
    await page.getByRole("button", { name: VF48.parametres, exact: true }).click();
    const modale = page.getByRole("dialog", { name: VF48.titreParametres });
    await modale.getByRole("tab", { name: VF48.ongletImputation, exact: true }).click();
    const categorie = modale.getByLabel(VF48.categorie, { exact: true });
    await expect(categorie).toHaveAccessibleDescription(new RegExp(VF48.aideCategorie));
    const premierForfait = modale.getByLabel(new RegExp(VF48.prefixeForfait)).first();
    await expect(premierForfait).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
    await premierForfait.fill("1000.5");

    // Act
    await modale.getByRole("button", { name: VF48.enregistrer, exact: true }).click();

    // Assert
    await expect(modale.getByText(VF48.forfaitInvalide)).toBeVisible();
    await expect(premierForfait).toHaveAttribute("aria-invalid", "true");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
    await modale.getByRole("button", { name: VF48.fermer, exact: true }).click();
    await expect(modale).toBeHidden();
  });

  test("le détail d'une demande servie montre son coût de revient et la référence de son imputation", async ({ page }) => {
    // Arrange
    await simulerUneDemandeServie(page);

    // Act
    await page.goto(`${VF48.cheminExamen}&onglet=acceptees&demande=${VF48.demandeServie}`);

    // Assert
    const cout = page.getByRole("region", { name: VF48.titreCout });
    await expect(cout).toBeVisible();
    await expect(cout).toContainText(VF48.imputeConsommation);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
