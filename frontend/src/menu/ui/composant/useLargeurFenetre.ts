import { useSyncExternalStore } from "react";

function abonner(rappel: () => void): () => void {
  window.addEventListener("resize", rappel);
  return () => window.removeEventListener("resize", rappel);
}

/** Largeur courante de la fenêtre, suivie au redimensionnement (aucun état copié dans un effet). */
export function useLargeurFenetre(): number {
  return useSyncExternalStore(abonner, () => window.innerWidth);
}
