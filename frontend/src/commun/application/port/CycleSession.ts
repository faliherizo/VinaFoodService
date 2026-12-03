/** Motif de fermeture d'une session : expiration (jeton échu ou refusé par l'API) ou déconnexion volontaire. */
export type MotifFermeture = "expiree" | "deconnexion";

/** Ouverture et fermeture de la session de l'onglet (MT-02 ter), observables pour que la garde réagisse aussitôt. */
export interface CycleSession {
  ouvrir(jeton: string): void;
  fermer(motif: MotifFermeture): void;
  motifFermeture(): MotifFermeture | null;
  /** Avise l'écouteur de toute ouverture ou fermeture ; rend la fonction de désabonnement. */
  abonner(ecouteur: () => void): () => void;
}
