import type { Page } from "../src/session";
import { expect, test } from "../src/session";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { VF12, VF15, VF55 } from "../src/donnees";

/** Données du site téléchargées, augmentées d'une réception attendue fictive dont l'avis du fournisseur annonce l'article. */
async function receptionAvisee(page: Page): Promise<void> {
  await page.route(VF15.routePaquet, async (route) => {
    const reponse = await route.fetch();
    const paquet = await reponse.json() as Record<string, unknown>;
    await route.fulfill({ response: reponse, json: { ...paquet, receptions: [VF55.reception] } });
  });
}

async function telecharger(page: Page): Promise<void> {
  await receptionAvisee(page);
  await page.goto(VF15.chemin);
  await page.getByLabel(VF15.libelles.choixSite).selectOption({ label: VF15.site });
  await page.getByRole("button", { name: VF15.libelles.telecharger }).click();
  await expect(page.getByText(VF15.textes.validite)).toBeVisible();
}

async function ouvrirLots(page: Page): Promise<void> {
  await page.goto(VF12.chemin);
  await page.getByLabel(VF12.libelles.choixSite, { exact: true }).selectOption({ label: VF12.site });
  await page.getByRole("tab", { name: VF12.libelles.ongletLots }).click();
}

/**
 * VF-55 — lot du fournisseur et avis de livraison hors ligne (EF-39, EF-34, EF-38, ENF-15) : la saisie hors ligne propose ce que
 * l'avis annonce, refuse un lot hors de sa forme ; l'onglet des lots retrouve un lot par son numéro (rappel). Chaque état est
 * contrôlé (axe-core, débordement, cibles ≥ 44 px, superposition) à chaque largeur de référence. Rien n'est enregistré : la réception
 * vient d'un paquet simulé et la saisie refusée n'est pas mise en file. Le champ « Lot du fournisseur » de la modale du constat en
 * ligne est éprouvé par `PageReception.test.tsx` et le scénario BDD 71 (la réception de démonstration n'est pas commencée).
 */
test.describe("VF-55 — lot du fournisseur conservé et avis hors ligne", () => {
  test("la saisie hors ligne propose la quantité, la péremption et le lot annoncés (EF-38, EF-39)", async ({ page }) => {
    // Act
    await telecharger(page);

    // Assert
    await expect(page.getByText(VF55.textes.propose)).toBeVisible();
    await expect(page.getByLabel(VF15.libelles.quantiteLivree)).toHaveValue(VF55.quantite);
    await expect(page.getByLabel(VF55.libelles.peremption)).toHaveValue(VF55.peremption);
    await expect(page.getByLabel(VF55.libelles.numeroLot)).toHaveValue(VF55.lot);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("un lot du fournisseur hors de sa forme est refusé avant la mise en file (ENF-15)", async ({ page }) => {
    // Arrange
    await telecharger(page);
    await page.getByLabel(VF55.libelles.numeroLot).fill(VF55.lotMalForme);

    // Act
    await page.getByRole("button", { name: VF15.libelles.enregistrerConstat }).click();

    // Assert
    await expect(page.getByRole("alert")).toContainText(VF55.textes.lotInvalide);
    await expect(page.getByText(VF15.textes.enAttente)).toHaveCount(0);
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("l'onglet des lots retrouve un lot par son numéro de fournisseur (EF-34, rappel)", async ({ page }) => {
    // Arrange
    await ouvrirLots(page);
    const recherche = page.getByRole("search");

    // Act
    await recherche.getByLabel(VF55.libelles.rechercheNumero).fill(VF12.lotDemo.toLowerCase());
    await recherche.getByRole("button", { name: VF55.libelles.chercher, exact: true }).click();

    // Assert
    await expect(page.getByRole("table", { name: VF12.libelles.lots })).toContainText(VF12.lotDemo);
    await expect(recherche.getByRole("button", { name: VF55.libelles.effacer })).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });

  test("l'onglet des lots dit qu'aucun lot en stock ne porte un numéro inconnu (EF-34)", async ({ page }) => {
    // Arrange
    await ouvrirLots(page);
    const recherche = page.getByRole("search");

    // Act
    await recherche.getByLabel(VF55.libelles.rechercheNumero).fill(VF55.numeroInconnu);
    await recherche.getByRole("button", { name: VF55.libelles.chercher, exact: true }).click();

    // Assert
    await expect(page.getByText(VF55.textes.aucunNumero)).toBeVisible();
    await verifierConformite(page);
    await verifierSansSuperposition(page, "main");
  });
});
