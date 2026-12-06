/**
 * Stockage persistant du navigateur, chiffré (ADR 0153) : des valeurs sérialisables par nom, qui survivent à la fermeture de
 * l'onglet et à la perte du réseau ; rien n'y est écrit en clair.
 */
export interface StockageLocal {
  lire<T>(nom: string): Promise<T | null>;
  ecrire(nom: string, valeur: unknown): Promise<void>;
  /** Efface toutes les valeurs et la clé de chiffrement. */
  effacer(): Promise<void>;
}
