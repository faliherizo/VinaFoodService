/** Première attente avant de rouvrir le flux du compteur, doublée à chaque échec (VF-77, ADR 0194). */
export const ATTENTE_INITIALE_MS = 1_000;
/** Attente la plus longue entre deux tentatives : la relecture d'une minute du compteur prend le relais. */
export const ATTENTE_MAXIMALE_MS = 60_000;

/**
 * Attente avant la tentative de rang `tentative` (0 pour la première) : 1 s doublée à chaque échec, 60 s au plus, dont la moitié est
 * tirée au hasard (`aleatoire` dans [0, 1[) pour que les onglets et les postes ne se reconnectent pas tous ensemble. Le serveur peut
 * imposer plus (`minimumMs`, son `Retry-After`) : l'attente n'est jamais plus courte.
 */
export function attenteReconnexion(tentative: number, aleatoire: number, minimumMs: number | null = null): number {
  const plafond = Math.min(ATTENTE_MAXIMALE_MS, ATTENTE_INITIALE_MS * 2 ** Math.max(0, tentative));
  return Math.max(minimumMs ?? 0, Math.round(plafond / 2 + (plafond / 2) * Math.min(Math.max(aleatoire, 0), 1)));
}
