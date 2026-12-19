import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF21 } from "../src/donnees";

const LIGNE_EN_ECART = new RegExp(`${VF21.facture}.*${VF21.article}`);

/**
 * VF-21 — contrôle des prix facturés (EF-43) : chaque état de l'écran et de ses modales est contrôlé (axe-core, débordement, cibles
 * ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est enregistré : la commande inconnue et le refus sans motif sont
 * refusés par le serveur, et les paramètres ne sont pas remplacés ; le jeu de démonstration reste intact d'un tir à l'autre.
 */
test.describe("VF-21 — contrôle des prix facturés, demandes de crédit et de charge", () => {
  test("la semaine filtrée liste la ligne en écart et la demande qui la porte déjà (EF-43)", async ({ page }) => {
    // Act
    await page.goto(VF21.chemin);

    // Assert
    await expect(page.getByRole("heading", { level: 1, name: VF21.libelles.titre })).toBeVisible();
    await expect(page.getByLabel(VF21.libelles.semaine, { exact: true })).toHaveValue(VF21.semaine);
    const lignes = page.getByRole("tabpanel", { name: VF21.libelles.ongletLignes });
    const ligne = lignes.getByRole("row", { name: LIGNE_EN_ECART });
    // Une ligne portée par une demande montre la demande dans « Suite », et non son statut : l'écart signé dit qu'elle est en écart.
    await expect(ligne).toContainText(VF21.textes.ecartLu);
    await expect(ligne).toContainText(VF21.demande);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("« Écarts seulement » garde la ligne en écart (EF-43)", async ({ page }) => {
    // Arrange
    await page.goto(VF21.chemin);

    // Act
    await page.getByLabel(VF21.libelles.ecartsSeulement).click();

    // Assert
    // La case suit l'adresse, mise à jour dans une transition du routeur : `check()` lirait l'état avant ce rendu.
    await expect(page.getByLabel(VF21.libelles.ecartsSeulement)).toBeChecked();
    await expect(page).toHaveURL(/ecarts=1/);
    await expect(page.getByRole("tabpanel", { name: VF21.libelles.ongletLignes }).getByRole("row", { name: LIGNE_EN_ECART }))
      .toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("l'onglet des demandes liste la demande de crédit émise (EF-43)", async ({ page }) => {
    // Arrange
    await page.goto(VF21.chemin);

    // Act
    await page.getByRole("tab", { name: VF21.libelles.ongletDemandes }).click();

    // Assert
    const demandes = page.getByRole("tabpanel", { name: VF21.libelles.ongletDemandes });
    await expect(demandes.getByRole("row", { name: new RegExp(VF21.demande) })).toContainText(VF21.textes.emise);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("refuser une demande émise sans motif est refusé, rien n'est consigné (ADR 0104)", async ({ page }) => {
    // Arrange
    await page.goto(VF21.chemin);
    await page.getByRole("tab", { name: VF21.libelles.ongletDemandes }).click();
    await page.getByRole("button", { name: VF21.libelles.ouvrirDemande }).click();
    const modale = page.getByRole("dialog", { name: VF21.libelles.titreDemande });
    await expect(modale.getByText(VF21.facture)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");

    // Act
    await modale.getByRole("button", { name: VF21.libelles.refusee, exact: true }).click();

    // Assert
    await expect(modale.getByText(VF21.textes.motifInvalide)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("la saisie d'une facture nomme la commande introuvable", async ({ page }) => {
    // Arrange
    await page.goto(VF21.chemin);
    await page.getByRole("button", { name: VF21.libelles.saisir }).click();
    const modale = page.getByRole("dialog", { name: VF21.libelles.titreSaisie });
    await modale.getByLabel(VF21.libelles.numeroCommande).fill(VF21.commandeInconnue);
    await verifierConformite(page);

    // Act
    await modale.getByRole("button", { name: VF21.libelles.charger }).click();

    // Assert
    await expect(modale.getByText(VF21.textes.commandeIntrouvable)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
  });

  test("les paramètres de contrôle se lisent dans leur modale, sans être remplacés", async ({ page }) => {
    // Arrange
    await page.goto(VF21.chemin);

    // Act
    await page.getByRole("button", { name: VF21.libelles.parametres }).click();

    // Assert
    const modale = page.getByRole("dialog", { name: VF21.libelles.titreParametres });
    await expect(modale.getByLabel(VF21.libelles.tolerancePourcentage)).not.toHaveValue("");
    await verifierConformite(page);
    await verifierSansSuperposition(page, "dialog");
    await modale.getByRole("button", { name: VF21.libelles.fermer }).click();
    await expect(modale).toBeHidden();
  });
});
