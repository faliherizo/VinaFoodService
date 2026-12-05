import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import type { Locator, Page } from "@playwright/test";
import { ajouterPhoto, creerRecette, nomUnique } from "../src/api";
import { verifierConformite, verifierSansSuperposition } from "../src/conformite";
import { MT01, VF04B } from "../src/donnees";
import { expect, test } from "../src/session";

const L = VF04B.libelles;

/** CA-11 : la fiche imprimée garde ses ingrédients, sa préparation, ses allergènes et son service. */
async function verifierSectionsImprimees(page: Page): Promise<void> {
  for (const section of VF04B.impression.sectionsGardees) {
    await expect(page.getByRole("heading", { name: section, exact: true })).toBeVisible();
  }
}
const X = VF04B.textes;
const IMAGE = readFileSync(fileURLToPath(new URL(`../${VF04B.image.chemin}`, import.meta.url)));

function fiche(recette: string): string {
  return `/planification/recettes/${recette}`;
}

function carte(page: Page): Locator {
  return page.getByRole("region", { name: L.titreCarte });
}

/** Contrôle la page, ou la modale ouverte : axe-core, débordement horizontal, cibles et superposition. */
async function controler(page: Page, portee?: string): Promise<void> {
  await verifierConformite(page);
  await verifierSansSuperposition(page, portee);
}

async function ouvrirAjout(page: Page): Promise<Locator> {
  await carte(page).getByRole("button", { name: L.ajouter }).click();
  const modale = page.getByRole("dialog");
  await expect(modale).toBeVisible();
  return modale;
}

/**
 * VF-04b — photographies de recette (EF-07) : album vide, ajout par l'interface, refus du serveur, navigation, texte de
 * remplacement, retrait confirmé et impression, contrôlés à chaque largeur de référence. Chaque tir crée sa recette par l'API :
 * aucune largeur ne voit les photographies d'une autre. Libellés et données viennent de `donnees/vf04b-photos.json`.
 */
test.describe("VF-04b — photographies de recette", () => {
  let recette = "";

  test.beforeEach(async ({ request }) => {
    recette = await creerRecette(request, MT01.tenantDemo, nomUnique(VF04B.gabaritRecette), VF04B.portionsBase);
  });

  test("un album vide l'annonce et propose l'ajout ; la modale d'ajout est conforme (EF-07)", async ({ page }) => {
    // Act
    await page.goto(fiche(recette));

    // Assert
    await expect(carte(page).getByText(X.aucune)).toBeVisible();
    await controler(page);
    const modale = await ouvrirAjout(page);
    await controler(page, "dialog[open]");
    await modale.getByRole("button", { name: L.fermer }).click();
    await expect(modale).toBeHidden();
  });

  test("la conseillère ajoute une photo avec son texte de remplacement : elle s'affiche nommée par ce texte", async ({ page }) => {
    // Arrange
    await page.goto(fiche(recette));
    const modale = await ouvrirAjout(page);
    await modale.getByLabel(L.fichier).setInputFiles({ name: VF04B.image.nom, mimeType: VF04B.image.typeMedia, buffer: IMAGE });
    await modale.getByLabel(L.texte).fill(VF04B.texteRemplacement);

    // Act
    await modale.getByRole("button", { name: L.envoyer }).click();

    // Assert
    await expect(modale).toBeHidden();
    const image = carte(page).getByRole("img", { name: VF04B.texteRemplacement });
    await expect(image).toBeVisible();
    await expect.poll(() => image.evaluate((element: HTMLImageElement) => element.complete && element.naturalWidth)).toBeGreaterThan(0);
    await controler(page);
  });

  test("un fichier qui n'est pas une image, sans texte, est refusé champ par champ ; la modale en erreur reste conforme", async ({ page }) => {
    // Arrange
    await page.goto(fiche(recette));
    const modale = await ouvrirAjout(page);
    await modale.getByLabel(L.fichier).setInputFiles({ name: VF04B.fichierRefuse.nom, mimeType: VF04B.fichierRefuse.typeMedia,
      buffer: Buffer.from(VF04B.fichierRefuse.contenu) });

    // Act
    await modale.getByRole("button", { name: L.envoyer }).click();

    // Assert
    await expect(modale.getByText(X.formatRefuse)).toBeVisible();
    await expect(modale.getByText(X.texteRefuse)).toBeVisible();
    await expect(modale.getByLabel(L.fichier)).toHaveAttribute("aria-invalid", "true");
    await controler(page, "dialog[open]");
  });

  test("deux photos se parcourent par boutons, la position écrite ; le texte se modifie, la photo se retire", async ({ page, request }) => {
    // Arrange
    await ajouterPhoto(request, MT01.tenantDemo, recette, { octets: IMAGE, typeMedia: VF04B.image.typeMedia, texte: VF04B.texteRemplacement });
    await ajouterPhoto(request, MT01.tenantDemo, recette, { octets: IMAGE, typeMedia: VF04B.image.typeMedia, texte: VF04B.secondeTexte });
    await page.goto(fiche(recette));
    await expect(carte(page).getByRole("img", { name: VF04B.texteRemplacement })).toBeVisible();

    // Act
    await carte(page).getByRole("button", { name: L.suivante }).click();

    // Assert
    await expect(carte(page).getByText(X.positionDeuxSurDeux)).toBeVisible();
    await expect(carte(page).getByRole("button", { name: L.suivante })).toBeDisabled();
    await controler(page);
    await carte(page).getByRole("button", { name: L.modifierTexte }).click();
    const texte = page.getByRole("dialog");
    await controler(page, "dialog[open]");
    await texte.getByLabel(L.texte).fill(VF04B.texteModifie);
    await texte.getByRole("button", { name: L.enregistrerTexte }).click();
    await expect(carte(page).getByRole("img", { name: VF04B.texteModifie })).toBeVisible();
    await carte(page).getByRole("button", { name: L.retirer }).click();
    const retrait = page.getByRole("dialog");
    await controler(page, "dialog[open]");
    await retrait.getByRole("button", { name: L.confirmerRetrait }).click();
    await expect(carte(page).getByRole("img", { name: VF04B.texteRemplacement })).toBeVisible();
    await expect(carte(page).getByRole("button", { name: L.suivante })).toHaveCount(0);
  });

  test("l'impression montre la fiche et sa photo, sans commandes ni navigation", async ({ page, request }) => {
    // Arrange
    await ajouterPhoto(request, MT01.tenantDemo, recette, { octets: IMAGE, typeMedia: VF04B.image.typeMedia, texte: VF04B.texteRemplacement });
    await page.goto(fiche(recette));
    await expect(carte(page).getByRole("img", { name: VF04B.texteRemplacement })).toBeVisible();

    // Act
    await page.emulateMedia({ media: "print" });

    // Assert
    await expect(carte(page).getByRole("img", { name: VF04B.texteRemplacement })).toBeVisible();
    await expect(page.getByRole("group", { name: L.commandesRecette })).toBeHidden();
    await expect(carte(page).getByRole("button", { name: L.ajouter })).toBeHidden();
    await expect(page.locator("header.bandeau")).toBeHidden();
    await expect(page.getByRole("heading", { name: VF04B.impression.historique })).toBeHidden();
    await verifierSectionsImprimees(page);
  });
});
