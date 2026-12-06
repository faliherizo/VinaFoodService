/** Réseau vu par le navigateur : en ligne ou non, et ses changements. */
export interface EtatReseau {
  estEnLigne(): boolean;
  /** Rend la fonction de désabonnement. */
  abonner(ecouteur: () => void): () => void;
}
