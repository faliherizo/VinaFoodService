import type { Enveloppe, StockageBrut } from "./StockageChiffre";

const VERSION = 1;
const ENVELOPPES = "enveloppes";
const CLES = "cles";
const CLE_CHIFFREMENT = "chiffrement";

function attendre<T>(requete: IDBRequest<T>): Promise<T> {
  return new Promise((resolu, rejete) => {
    requete.onsuccess = () => { resolu(requete.result); };
    requete.onerror = () => { rejete(requete.error ?? new Error("IndexedDB")); };
  });
}

/**
 * Persistance IndexedDB, une base par nom (le nom porte le tenant) : enveloppes chiffrées et clé de chiffrement non extractible
 * (clonage structuré d'une `CryptoKey`, jamais ses octets), ouverte à la première requête.
 */
export class StockageIndexedDb implements StockageBrut {
  private base: Promise<IDBDatabase> | null = null;

  constructor(private readonly nom: string, private readonly fabrique: () => IDBFactory = () => indexedDB) {}

  async lire(nom: string): Promise<Enveloppe | null> {
    const valeur = await attendre((await this.magasin(ENVELOPPES, "readonly")).get(nom)) as Enveloppe | undefined;
    return valeur ?? null;
  }

  async ecrire(nom: string, enveloppe: Enveloppe): Promise<void> {
    await attendre((await this.magasin(ENVELOPPES, "readwrite")).put(enveloppe, nom));
  }

  async effacer(): Promise<void> {
    await attendre((await this.magasin(ENVELOPPES, "readwrite")).clear());
    await attendre((await this.magasin(CLES, "readwrite")).clear());
  }

  async cleChiffrement(): Promise<CryptoKey | null> {
    const valeur = await attendre((await this.magasin(CLES, "readonly")).get(CLE_CHIFFREMENT)) as CryptoKey | undefined;
    return valeur ?? null;
  }

  async conserverCleChiffrement(cle: CryptoKey): Promise<void> {
    await attendre((await this.magasin(CLES, "readwrite")).put(cle, CLE_CHIFFREMENT));
  }

  private async magasin(nom: string, mode: IDBTransactionMode): Promise<IDBObjectStore> {
    return (await this.ouvrir()).transaction(nom, mode).objectStore(nom);
  }

  private ouvrir(): Promise<IDBDatabase> {
    this.base ??= new Promise((resolu, rejete) => {
      const ouverture = this.fabrique().open(this.nom, VERSION);
      ouverture.onupgradeneeded = () => {
        ouverture.result.createObjectStore(ENVELOPPES);
        ouverture.result.createObjectStore(CLES);
      };
      ouverture.onsuccess = () => { resolu(ouverture.result); };
      ouverture.onerror = () => { rejete(ouverture.error ?? new Error("IndexedDB")); };
    });
    return this.base;
  }
}
