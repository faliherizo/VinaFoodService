import type { Page } from "@playwright/test";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF43 } from "../src/donnees";

/**
 * Canal activé pour cette page seulement : les références réelles sont relues puis marquées « avis offert ». Le paramètre du
 * tenant n'est jamais modifié, ce qui garde le tir rejouable et sans effet sur les autres largeurs jouées en parallèle.
 */
async function offrirAvisParCourriel(page: Page): Promise<void> {
  await page.route(VF43.routeReferences, async (route) => {
    const reponse = await route.fetch();
    const references = (await reponse.json()) as Record<string, unknown>;
    await route.fulfill({ response: reponse, json: { ...references, avisCourrielResident: true } });
  });
}

/** Refus du consentement tel que le serveur le rend (ADR 0171), sans rien enregistrer. */
async function refuserLeDepotSansConsentement(page: Page): Promise<void> {
  await page.route(VF43.routeDepot, (route) => route.request().method() === "POST"
    ? route.fulfill({ status: 400, contentType: "application/problem+json", body: JSON.stringify({ status: 400,
      code: "commun.validation.invalide", erreurs: [{ champ: "consentementAvis", code: "traiteur.avis.consentement-requis" }] }) })
    : route.fallback());
}

/**
 * VF-43 — avis au résident par courriel consenti (ADR 0171) : la case du paramètre dans la modale du chef, puis l'adresse et le
 * consentement du formulaire du résident, au repos et en erreur, sont contrôlés (axe-core, débordement, cibles, superposition) à
 * chaque largeur de référence. Aucune écriture : la modale est fermée sans enregistrer et le dépôt est simulé.
 */
test.describe("VF-43 — avis au résident par courriel", () => {
  test("les paramètres du traiteur offrent l'avis par courriel, décrit par son aide", async ({ page }) => {
    // Arrange
    await page.goto(VF43.cheminExamen);

    // Act
    await page.getByRole("button", { name: VF43.parametres, exact: true }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: VF43.titreParametres });
    const avis = modale.getByRole("checkbox", { name: VF43.caseAvis, exact: true });
    await expect(avis).toBeVisible();
    await expect(avis).toHaveAccessibleDescription(new RegExp(VF43.aideAvis));
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
    await modale.getByRole("button", { name: VF43.fermer, exact: true }).click();
    await expect(modale).toBeHidden();
  });

  test("le résident donne une adresse : le consentement non coché est nommé sur sa case", async ({ page }) => {
    // Arrange
    await offrirAvisParCourriel(page);
    await refuserLeDepotSansConsentement(page);
    await page.goto(VF43.cheminNouvelleDemande);
    const formulaire = page.getByRole("form", { name: VF43.formulaire });
    const groupe = formulaire.getByRole("group", { name: VF43.groupeAvis });
    await expect(groupe).toBeVisible();
    const consentement = groupe.getByRole("checkbox", { name: VF43.consentement, exact: true });
    await expect(consentement).not.toBeChecked();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
    await groupe.getByLabel(VF43.courriel, { exact: true }).fill(VF43.courrielFictif);

    // Act
    await formulaire.getByRole("button", { name: VF43.envoyer, exact: true }).click();

    // Assert
    await expect(groupe.getByText(VF43.consentementRequis)).toBeVisible();
    await expect(consentement).toHaveAttribute("aria-invalid", "true");
    await expect(page).toHaveURL(new RegExp(`${VF43.cheminNouvelleDemande}$`));
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
