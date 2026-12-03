import type { ReactNode } from "react";
import { Navigate, useLocation } from "react-router";
import { useSessionObservee } from "../../application/cas-utilisation/useSession";
import { cheminConnexion } from "../../domaine/regle/cheminConnexion";

interface Proprietes {
  readonly children: ReactNode;
}

/**
 * Aucune page de l'application sans session ouverte (MT-02 ter, règle 3) : session absente, expirée ou fermée sur un refus de
 * l'API → page de connexion, avec la page demandée et le motif. Réagit aussitôt à une fermeture (déconnexion, 401).
 */
export function GardeSession({ children }: Proprietes) {
  const session = useSessionObservee();
  const position = useLocation();
  if (session.estOuverte()) return children;
  const motif = session.motifFermeture() ?? (session.jeton() === "" ? null : "expiree");
  return <Navigate to={cheminConnexion(position.pathname + position.search, motif)} replace />;
}
