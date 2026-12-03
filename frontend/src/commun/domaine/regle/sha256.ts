const CONSTANTES = [
  0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5, 0xd807aa98, 0x12835b01, 0x243185be,
  0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174, 0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa,
  0x5cb0a9dc, 0x76f988da, 0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967, 0x27b70a85,
  0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85, 0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3,
  0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070, 0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f,
  0x682e6ff3, 0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2,
];
const INITIAL = [0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a, 0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19];

/** Mots de 32 bits gros-boutistes : la lecture d'une `DataView` rend toujours un nombre. */
const mots = (valeurs: readonly number[]): DataView => {
  const vue = new DataView(new ArrayBuffer(valeurs.length * 4));
  valeurs.forEach((valeur, i) => { vue.setUint32(i * 4, valeur); });
  return vue;
};
const K = mots(CONSTANTES);
const lire = (vue: DataView, indice: number): number => vue.getUint32(indice * 4);
const ecrire = (vue: DataView, indice: number, valeur: number): void => { vue.setUint32(indice * 4, valeur >>> 0); };
const rotation = (valeur: number, decalage: number): number => (valeur >>> decalage) | (valeur << (32 - decalage));

/** Message complété (FIPS 180-4 §5.1.1) : bit 1, zéros, longueur en bits sur 64 bits gros-boutiste. */
function completer(octets: Uint8Array): DataView {
  const taille = Math.ceil((octets.length + 9) / 64) * 64;
  const bloc = new Uint8Array(taille);
  bloc.set(octets);
  bloc[octets.length] = 0x80;
  const vue = new DataView(bloc.buffer);
  vue.setUint32(taille - 8, Math.floor(octets.length / 0x20000000));
  vue.setUint32(taille - 4, (octets.length * 8) >>> 0);
  return vue;
}

/** Les 64 mots du bloc : 16 lus, 48 dérivés. */
function etendre(message: DataView, bloc: number): DataView {
  const w = new DataView(new ArrayBuffer(256));
  for (let i = 0; i < 16; i++) ecrire(w, i, message.getUint32(bloc + i * 4));
  for (let i = 16; i < 64; i++) {
    const s0 = rotation(lire(w, i - 15), 7) ^ rotation(lire(w, i - 15), 18) ^ (lire(w, i - 15) >>> 3);
    const s1 = rotation(lire(w, i - 2), 17) ^ rotation(lire(w, i - 2), 19) ^ (lire(w, i - 2) >>> 10);
    ecrire(w, i, lire(w, i - 16) + s0 + lire(w, i - 7) + s1);
  }
  return w;
}

/** Un tour de compression sur les huit variables de travail. */
function tour(v: DataView, k: number, w: number): void {
  const [a, b, c, d, e, f, g, h] = [0, 1, 2, 3, 4, 5, 6, 7].map((indice) => lire(v, indice)) as [number, number, number, number,
    number, number, number, number];
  const t1 = (h + (rotation(e, 6) ^ rotation(e, 11) ^ rotation(e, 25)) + ((e & f) ^ (~e & g)) + k + w) >>> 0;
  const t2 = ((rotation(a, 2) ^ rotation(a, 13) ^ rotation(a, 22)) + ((a & b) ^ (a & c) ^ (b & c))) >>> 0;
  [t1 + t2, a, b, c, d + t1, e, f, g].forEach((valeur, indice) => { ecrire(v, indice, valeur); });
}

/** Compression d'un bloc de 64 octets dans l'état courant. */
function compresser(etat: DataView, message: DataView, bloc: number): void {
  const w = etendre(message, bloc);
  const v = new DataView(etat.buffer.slice(0));
  for (let i = 0; i < 64; i++) tour(v, lire(K, i), lire(w, i));
  for (let i = 0; i < 8; i++) ecrire(etat, i, lire(etat, i) + lire(v, i));
}

/**
 * Empreinte SHA-256 (FIPS 180-4) d'un texte UTF-8, sans dépendre de `crypto.subtle` — absent hors contexte sécurisé : le défi PKCE
 * (ST-14, RFC 7636) doit pouvoir se calculer partout où le client est servi.
 */
export function sha256(texte: string): Uint8Array {
  const etat = mots(INITIAL);
  const message = completer(new TextEncoder().encode(texte));
  for (let bloc = 0; bloc < message.byteLength; bloc += 64) compresser(etat, message, bloc);
  return new Uint8Array(etat.buffer);
}
