import type { StockageLocal } from "../../application/port/StockageLocal";

/** Enveloppe chiffrée : vecteur d'initialisation et texte chiffré (AES-GCM, authentifié). */
export interface Enveloppe {
  readonly iv: Uint8Array<ArrayBuffer>;
  readonly donnees: ArrayBuffer;
}

/**
 * Persistance brute, sans logique : enveloppes chiffrées par nom, et la clé de chiffrement elle-même, conservée comme `CryptoKey`
 * non extractible (jamais ses octets).
 */
export interface StockageBrut {
  lire(nom: string): Promise<Enveloppe | null>;
  ecrire(nom: string, enveloppe: Enveloppe): Promise<void>;
  effacer(): Promise<void>;
  cleChiffrement(): Promise<CryptoKey | null>;
  conserverCleChiffrement(cle: CryptoKey): Promise<void>;
}

const OCTETS_IV = 12;

/**
 * Stockage chiffré (ADR 0153) : chaque écriture est chiffrée en AES-GCM 256 par une clé générée dans le navigateur, non
 * extractible, que la persistance conserve sans que ses octets soient lisibles ; un nouvel IV aléatoire par écriture. Une
 * enveloppe altérée est refusée (authentification GCM).
 */
export class StockageChiffre implements StockageLocal {
  private cle: Promise<CryptoKey> | null = null;

  constructor(private readonly brut: StockageBrut, private readonly subtil: SubtleCrypto = crypto.subtle) {}

  async lire<T>(nom: string): Promise<T | null> {
    const enveloppe = await this.brut.lire(nom);
    if (enveloppe === null) return null;
    const clair = await this.subtil.decrypt({ name: "AES-GCM", iv: enveloppe.iv }, await this.cleChiffrement(), enveloppe.donnees);
    return JSON.parse(new TextDecoder().decode(clair)) as T;
  }

  async ecrire(nom: string, valeur: unknown): Promise<void> {
    const iv = crypto.getRandomValues(new Uint8Array(OCTETS_IV));
    const donnees = await this.subtil.encrypt({ name: "AES-GCM", iv }, await this.cleChiffrement(),
      new TextEncoder().encode(JSON.stringify(valeur)));
    await this.brut.ecrire(nom, { iv, donnees });
  }

  async effacer(): Promise<void> {
    this.cle = null;
    await this.brut.effacer();
  }

  private cleChiffrement(): Promise<CryptoKey> {
    this.cle ??= this.obtenirCle();
    return this.cle;
  }

  private async obtenirCle(): Promise<CryptoKey> {
    const conservee = await this.brut.cleChiffrement();
    if (conservee !== null) return conservee;
    const cle = await this.subtil.generateKey({ name: "AES-GCM", length: 256 }, false, ["encrypt", "decrypt"]);
    await this.brut.conserverCleChiffrement(cle);
    return cle;
  }
}
