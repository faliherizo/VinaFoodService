import type { StockageLocal } from "../commun/application/port/StockageLocal";

/** Stockage local en mémoire : chaque valeur est copiée (sérialisée) comme le ferait le stockage chiffré. */
export class StockageMemoire implements StockageLocal {
  readonly valeurs = new Map<string, string>();
  effacements = 0;

  lire<T>(nom: string): Promise<T | null> {
    const valeur = this.valeurs.get(nom);
    return Promise.resolve(valeur === undefined ? null : JSON.parse(valeur) as T);
  }

  ecrire(nom: string, valeur: unknown): Promise<void> {
    this.valeurs.set(nom, JSON.stringify(valeur));
    return Promise.resolve();
  }

  effacer(): Promise<void> {
    this.valeurs.clear();
    this.effacements += 1;
    return Promise.resolve();
  }
}
