import { describe, expect, it } from "vitest";
import type { StockageLocal } from "../commun/application/port/StockageLocal";

/**
 * Contrat du port `StockageLocal` (VF-15), exécuté contre chaque implémentation : le double mémoire et le stockage chiffré sur
 * IndexedDB. Une valeur relue est égale à celle écrite ; une valeur absente est `null` ; l'effacement vide tout.
 */
export function contratStockageLocal(nom: string, creer: () => StockageLocal): void {
  describe(`StockageLocal — ${nom}`, () => {
    it("relit la valeur écrite", async () => {
      // Arrange
      const stockage = creer();
      await stockage.ecrire("operations", [{ id: "op-1", quantite: 12.5 }]);

      // Act
      const relue = await stockage.lire<unknown>("operations");

      // Assert
      expect(relue).toEqual([{ id: "op-1", quantite: 12.5 }]);
    });

    it("rend null pour une valeur jamais écrite", async () => {
      // Arrange
      const stockage = creer();

      // Act
      const relue = await stockage.lire<unknown>("paquet");

      // Assert
      expect(relue).toBeNull();
    });

    it("remplace une valeur réécrite", async () => {
      // Arrange
      const stockage = creer();
      await stockage.ecrire("paquet", { version: 1 });
      await stockage.ecrire("paquet", { version: 2 });

      // Act
      const relue = await stockage.lire<unknown>("paquet");

      // Assert
      expect(relue).toEqual({ version: 2 });
    });

    it("efface toutes les valeurs, puis en accepte de nouvelles", async () => {
      // Arrange
      const stockage = creer();
      await stockage.ecrire("operations", []);
      await stockage.effacer();
      await stockage.ecrire("paquet", { version: 3 });

      // Act
      const relues = await Promise.all([stockage.lire<unknown>("operations"), stockage.lire<unknown>("paquet")]);

      // Assert
      expect(relues).toEqual([null, { version: 3 }]);
    });
  });
}
