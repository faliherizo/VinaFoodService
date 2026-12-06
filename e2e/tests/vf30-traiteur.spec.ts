import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF30 } from "../src/donnees";

/** Date du jour (AAAA-MM-JJ) : toujours en deçà du délai minimal, pour que la demande soit refusée et rien enregistré. */
function aujourdhui(): string {
  return new Date().toISOString().slice(0, 10);
}

/**
 * VF-30 — service de traiteur : l'espace résident (mes demandes, nouvelle demande) et l'examen des demandes d'un site sont
 * contrôlés (axe-core, débordement, cibles, superposition) à chaque largeur de référence. Seuls des refus sont provoqués : aucune
 * demande n'est enregistrée et le jeu de démonstration reste intact d'un tir à l'autre.
 */
test.describe("VF-30 — service de traiteur", () => {
  test("« Mes demandes » présente l'espace résident et mène à une nouvelle demande", async ({ page }) => {
    // Act
    await page.goto(VF30.cheminMesDemandes);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF30.titreMesDemandes })).toBeVisible();
    await expect(page.getByRole("link", { name: VF30.nouvelleDemande, exact: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une demande incomplète nomme chaque champ à corriger, sans rien envoyer", async ({ page }) => {
    // Arrange
    await page.goto(VF30.cheminNouvelleDemande);
    const formulaire = page.getByRole("form", { name: VF30.formulaire });
    await expect(formulaire).toBeVisible();
    await verifierConformite(page);

    // Act
    await formulaire.getByRole("button", { name: VF30.envoyer }).click();

    // Assert
    await expect(formulaire.getByText(VF30.typeRequis)).toBeVisible();
    await expect(formulaire.getByLabel(VF30.lieu)).toHaveAttribute("aria-invalid", "true");
    await expect(page).toHaveURL(new RegExp(`${VF30.cheminNouvelleDemande}$`));
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("une demande pour aujourd'hui est refusée : le délai minimal n'est pas respecté", async ({ page }) => {
    // Arrange
    await page.goto(VF30.cheminNouvelleDemande);
    const formulaire = page.getByRole("form", { name: VF30.formulaire });
    await expect(formulaire.getByLabel(VF30.type).locator("option").nth(1)).toBeAttached();
    await formulaire.getByLabel(VF30.site).selectOption({ index: 1 });
    await formulaire.getByLabel(VF30.type).selectOption({ index: 1 });
    await formulaire.getByLabel(VF30.date).fill(aujourdhui());
    await formulaire.getByLabel(VF30.heure).fill(VF30.heureFictive);
    await formulaire.getByLabel(VF30.personnes).fill(VF30.personnesFictives);
    await formulaire.getByLabel(VF30.lieu).fill(VF30.lieuFictif);

    // Act
    await formulaire.getByRole("button", { name: VF30.envoyer }).click();

    // Assert
    await expect(formulaire.getByText(VF30.delaiInsuffisant)).toBeVisible();
    await expect(page).toHaveURL(new RegExp(`${VF30.cheminNouvelleDemande}$`));
    await verifierConformite(page);
  });

  test("l'examen d'un site présente ses demandes par état", async ({ page }) => {
    // Act
    await page.goto(VF30.cheminExamen);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF30.titreExamen })).toBeVisible();
    await expect(page.getByRole("tablist", { name: VF30.ongletsExamen })).toBeVisible();
    await expect(page.getByRole("tab", { name: new RegExp(`^${VF30.ongletAExaminer}`), selected: true })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("les paramètres du service de traiteur sont conformes", async ({ page }) => {
    // Arrange
    await page.goto(VF30.cheminExamen);

    // Act
    await page.getByRole("button", { name: VF30.parametres, exact: true }).click();

    // Assert
    await expect(page.getByRole("dialog", { name: VF30.titreParametres })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog[open]");
  });
});
