import { describe, expect, it } from "vitest";
import { contratStockageLocal } from "../../../test/contratStockageLocal";
import { IndexedDbFactice } from "../../../test/IndexedDbFactice";
import { StockageMemoire } from "../../../test/StockageMemoire";
import { StockageChiffre } from "./StockageChiffre";
import { StockageIndexedDb } from "./StockageIndexedDb";

function chiffreSurIndexedDb(indexedDb = new IndexedDbFactice()) {
  const brut = new StockageIndexedDb("vinafood-synchronisation-tenant-a", indexedDb.fabrique);
  return { brut, stockage: new StockageChiffre(brut) };
}

contratStockageLocal("double mémoire", () => new StockageMemoire());
contratStockageLocal("chiffré sur IndexedDB", () => chiffreSurIndexedDb().stockage);

describe("StockageChiffre", () => {
  it("n'écrit jamais la valeur en clair", async () => {
    // Arrange
    const { brut, stockage } = chiffreSurIndexedDb();
    await stockage.ecrire("operations", { designation: "Farine tout usage" });

    // Act
    const enveloppe = await brut.lire("operations");

    // Assert
    expect(new TextDecoder().decode(enveloppe?.donnees)).not.toContain("Farine");
  });

  it("emploie un vecteur d'initialisation neuf à chaque écriture", async () => {
    // Arrange
    const { brut, stockage } = chiffreSurIndexedDb();
    await stockage.ecrire("a", 1);
    const premier = (await brut.lire("a"))?.iv;
    await stockage.ecrire("a", 1);

    // Act
    const second = (await brut.lire("a"))?.iv;

    // Assert
    expect(second).not.toEqual(premier);
  });

  it("conserve une clé non extractible, reprise par une nouvelle instance", async () => {
    // Arrange
    const indexedDb = new IndexedDbFactice();
    await chiffreSurIndexedDb(indexedDb).stockage.ecrire("paquet", { site: "Camp Nord" });

    // Act
    const relue = await chiffreSurIndexedDb(indexedDb).stockage.lire<unknown>("paquet");

    // Assert
    expect(relue).toEqual({ site: "Camp Nord" });
  });

  it("garde la clé hors de portée de l'exportation", async () => {
    // Arrange
    const { brut, stockage } = chiffreSurIndexedDb();
    await stockage.ecrire("a", 1);

    // Act
    const cle = await brut.cleChiffrement();

    // Assert
    expect(cle?.extractable).toBe(false);
  });

  it("refuse une enveloppe altérée", async () => {
    // Arrange
    const { brut, stockage } = chiffreSurIndexedDb();
    await stockage.ecrire("a", { quantite: 4 });
    const enveloppe = await brut.lire("a");
    const alteree = new Uint8Array(enveloppe?.donnees ?? new ArrayBuffer(0));
    alteree[0] = (alteree[0] ?? 0) ^ 1;
    await brut.ecrire("a", { iv: enveloppe?.iv ?? new Uint8Array(12), donnees: alteree.buffer });

    // Act & Assert
    await expect(stockage.lire("a")).rejects.toThrow();
  });
});

describe("StockageIndexedDb", () => {
  it("rejette une ouverture refusée par le navigateur", async () => {
    // Arrange
    const indexedDb = new IndexedDbFactice();
    indexedDb.echouer = "ouverture";
    const { brut } = chiffreSurIndexedDb(indexedDb);

    // Act & Assert
    await expect(brut.lire("a")).rejects.toThrow("échec");
  });

  it("rejette une requête refusée par le navigateur", async () => {
    // Arrange
    const indexedDb = new IndexedDbFactice();
    const { brut } = chiffreSurIndexedDb(indexedDb);
    await brut.lire("a");
    indexedDb.echouer = "requete";

    // Act & Assert
    await expect(brut.lire("a")).rejects.toThrow("échec");
  });

  it.each(["ouverture", "requete"] as const)("rejette un échec sans erreur fournie (%s)", async (cible) => {
    // Arrange
    const indexedDb = new IndexedDbFactice();
    const { brut } = chiffreSurIndexedDb(indexedDb);
    await brut.cleChiffrement();
    const autre = chiffreSurIndexedDb(indexedDb).brut;
    indexedDb.echouer = cible;
    indexedDb.estMuet = true;

    // Act & Assert
    await expect((cible === "ouverture" ? autre : brut).lire("a")).rejects.toThrow("IndexedDB");
  });

  it("ouvre par défaut l'IndexedDB du navigateur", async () => {
    // Arrange
    const indexedDb = new IndexedDbFactice();
    globalThis.indexedDB = indexedDb.fabrique();
    const brut = new StockageIndexedDb("vinafood-synchronisation-tenant-b");

    // Act
    await brut.ecrire("a", { iv: new Uint8Array(12), donnees: new ArrayBuffer(1) });

    // Assert
    expect(indexedDb.bases.has("vinafood-synchronisation-tenant-b")).toBe(true);
  });
});
