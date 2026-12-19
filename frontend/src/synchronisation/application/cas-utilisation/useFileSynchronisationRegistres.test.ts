import { describe, expect, it } from "vitest";
import { JOURNEE_REGISTRES, PAQUET, PAQUET_REGISTRES } from "../../../test/donneesSynchronisation";
import { fileDeTest } from "../../../test/fileSynchronisation";
import type { PaquetSite } from "../../domaine/modele/Synchronisation";
import type { FileSynchronisation } from "./useFileSynchronisation";

async function demarree(paquet: PaquetSite = PAQUET_REGISTRES) {
  const contexte = fileDeTest({ enLigne: false });
  await contexte.stockage().ecrire("operations", []);
  await contexte.stockage().ecrire("paquet", paquet);
  await contexte.file.demarrer();
  return contexte;
}

describe("FileSynchronisation — registres hors ligne (VF-40)", () => {
  it("met en file une production du jour, lue sur la dernière saisie du serveur pour ce mets", async () => {
    // Arrange
    const { file } = await demarree();

    // Act
    await file.saisirProduction({ typeRepasId: "diner", recetteId: "pate", planifiee: 60, produite: 57, servie: null, motifEcart: null },
      "Pâté chinois");

    // Assert
    expect(file.instantane().operations[0]).toMatchObject({ id: "op-1", siteId: "site-nord", statut: "EN_ATTENTE",
      designation: "Pâté chinois", charge: { type: "PRODUCTION_REPAS", production: { siteId: "site-nord", jour: "2026-12-05",
        produite: 57, luLe: "2026-12-05T10:50:00Z" } } });
  });

  it("lit une production sans saisie du serveur à l'instant du téléchargement", async () => {
    // Arrange
    const { file } = await demarree({ ...PAQUET_REGISTRES, production: { ...JOURNEE_REGISTRES, productions: [] } });

    // Act
    await file.saisirProduction({ typeRepasId: "diner", recetteId: "pate", planifiee: 60, produite: 57, servie: null, motifEcart: null },
      "Pâté chinois");

    // Assert
    expect(file.instantane().operations[0]?.charge).toMatchObject({ production: { luLe: PAQUET.validite.telechargeLe } });
  });

  it.each<[string, (file: FileSynchronisation) => Promise<void>, unknown]>([
    ["un surplus du jour", (file) => file.saisirSurplus({ typeRepasId: "diner", recetteId: "pate", portions: 8, lieuId: null,
      utiliserAuPlusTard: null }, "s"), { type: "SURPLUS_REPAS", surplus: { siteId: "site-nord", jour: "2026-12-05",
      typeRepasId: "diner", recetteId: "pate", portions: 8, lieuId: null, utiliserAuPlusTard: null } }],
    ["une mise au congélateur", (file) => file.saisirCongelation({ surplusId: "surplus-1", portions: 10, congeleLe: null,
      dureeId: "p3m", lieuId: null, precision: null }, "c"), { type: "CONGELATION_SURPLUS", congelation: { siteId: "site-nord",
      surplusId: "surplus-1", portions: 10, congeleLe: null, dureeId: "p3m", lieuId: null, precision: null } }],
    ["une sortie du congélateur", (file) => file.saisirSortie({ congelationId: "cong-1", portions: 4 }, "o"),
      { type: "SORTIE_CONGELATION", sortie: { congelationId: "cong-1", portions: 4, luLe: PAQUET.validite.telechargeLe } }],
    ["un lot reçu", (file) => file.saisirLot({ denreeId: "farine", quantite: 5, uniteId: "kg", peremption: null, numero: null,
      lieuId: null }, "l"), { type: "INSCRIPTION_LOT", lot: { siteId: "site-nord", denreeId: "farine", quantite: 5, uniteId: "kg",
      peremption: null, numero: null, lieuId: null } }],
  ])("met en file %s du site", async (_nom, saisir, charge) => {
    // Arrange
    const { file } = await demarree();

    // Act
    await saisir(file);

    // Assert
    expect(file.instantane().operations.map((operation) => operation.charge)).toEqual([charge]);
  });

  it("refuse une saisie de production sans registre téléchargé", async () => {
    // Arrange
    const { file } = await demarree(PAQUET);

    // Act
    const saisie = file.saisirSurplus({ typeRepasId: "diner", recetteId: "pate", portions: 8, lieuId: null, utiliserAuPlusTard: null }, "s");

    // Assert
    await expect(saisie).rejects.toThrow("Registre de production absent");
  });
});
