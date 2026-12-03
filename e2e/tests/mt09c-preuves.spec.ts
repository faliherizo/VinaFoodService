import { readFile } from "node:fs/promises";
import { expect, test } from "../src/session";
import { verifierConformite } from "../src/conformite";
import { MT09C } from "../src/donnees";

/** Noms des fichiers d'une archive ZIP, lus dans son répertoire central (signature 0x02014b50). */
function nomsDansLArchive(zip: Buffer): string[] {
  const signature = Buffer.from([0x50, 0x4b, 0x01, 0x02]);
  const noms: string[] = [];
  for (let position = zip.indexOf(signature); position >= 0; position = zip.indexOf(signature, position + 46)) {
    noms.push(zip.subarray(position + 46, position + 46 + zip.readUInt16LE(position + 28)).toString("utf8"));
  }
  return noms;
}

/** MT-09 c — isolement conforme (CA-2), période inversée refusée (CA-4), dossier de preuves complet téléchargé (CA-3). */
test.describe("MT-09 c — dossier de preuves de vérification", () => {
  test("l'isolement est conforme et le dossier de la période contient ses quatre pièces (CA-2 à CA-4)", async ({ page }) => {
    // Arrange
    await page.goto("/administration/preuves");
    await page.getByRole("button", { name: "Vérifier l'isolement" }).click();
    await expect(page.getByRole("status").filter({ hasText: MT09C.attendus.conforme })).toBeVisible();
    const filtres = page.getByRole("form", { name: "Filtrer les consultations" });
    await filtres.getByLabel("Premier jour").fill(MT09C.periodeInversee.debut);
    await filtres.getByLabel("Dernier jour").fill(MT09C.periodeInversee.fin);
    await filtres.getByRole("button", { name: "Filtrer" }).click();
    await expect(page.getByText(MT09C.attendus.periodeInvalide)).toBeVisible();
    await verifierConformite(page);
    await page.getByRole("button", { name: "Produire un dossier de preuves" }).click();
    const modale = page.getByRole("dialog");
    const aujourdhui = new Date().toISOString().slice(0, 10);
    await modale.getByLabel("Premier jour").fill(aujourdhui);
    await modale.getByLabel("Dernier jour").fill(aujourdhui);
    await verifierConformite(page);
    const telechargement = page.waitForEvent("download");

    // Act
    await modale.getByRole("button", { name: "Produire le dossier" }).click();

    // Assert
    const archive = await telechargement;
    expect(nomsDansLArchive(await readFile(await archive.path()))).toEqual(MT09C.attendus.pieces);
    await expect(page.getByRole("dialog")).toBeHidden();
  });
});
