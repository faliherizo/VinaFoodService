import { readFile } from "node:fs/promises";
import { expect, test } from "../src/session";
import { valeurUnique } from "../src/api";
import { verifierConformite } from "../src/conformite";
import { MT09 } from "../src/donnees";

/** Noms des fichiers d'une archive ZIP, lus dans son répertoire central (signature 0x02014b50). */
function nomsDansLArchive(zip: Buffer): string[] {
  const noms: string[] = [];
  for (let position = zip.indexOf(Buffer.from([0x50, 0x4b, 0x01, 0x02])); position >= 0;
    position = zip.indexOf(Buffer.from([0x50, 0x4b, 0x01, 0x02]), position + 46)) {
    const longueur = zip.readUInt16LE(position + 28);
    noms.push(zip.subarray(position + 46, position + 46 + longueur).toString("utf8"));
  }
  return noms;
}

/** MT-09 a — un motif trop court est refusé (CA-3) ; l'archive est remise, complète, et la demande consignée au registre (CA-1, CA-4). */
test.describe("MT-09 a — export complet d'un tenant", () => {
  test("l'archive motivée est téléchargée et la demande apparaît au registre (CA-1, CA-3, CA-4)", async ({ page }) => {
    // Arrange
    const motif = valeurUnique(MT09.gabaritMotif);
    await page.goto("/administration/portabilite");
    await page.getByRole("button", { name: "Exporter toutes les données" }).click();
    const modale = page.getByRole("dialog");
    await modale.getByLabel("Motif de l'export").fill(MT09.motifTropCourt);
    await modale.getByRole("button", { name: "Exporter l'archive" }).click();
    await expect(modale.getByText(MT09.attendus.motifInvalide)).toBeVisible();
    await verifierConformite(page);
    await modale.getByLabel("Motif de l'export").fill(motif);
    const telechargement = page.waitForEvent("download");

    // Act
    await modale.getByRole("button", { name: "Exporter l'archive" }).click();

    // Assert
    const archive = await telechargement;
    expect(archive.suggestedFilename()).toMatch(new RegExp(`^${MT09.attendus.prefixeFichier}\\d{8}T\\d{6}Z\\.zip$`));
    const noms = nomsDansLArchive(await readFile(await archive.path()));
    expect(noms).toEqual(expect.arrayContaining(MT09.attendus.fichiersObligatoires));
    await expect(page.getByRole("dialog")).toBeHidden();
    await expect(page.getByRole("cell", { name: motif })).toBeVisible();
    await verifierConformite(page);
  });
});
