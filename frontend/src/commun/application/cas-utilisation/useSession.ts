import { createContext, useContext, useSyncExternalStore } from "react";
import type { Session } from "../port/Session";

export const ContexteSession = createContext<Session | null>(null);

/** Session courante ; les clés de cache l'incluent pour qu'aucune donnée ne passe d'un tenant à l'autre. */
export function useSession(): Session {
  const session = useContext(ContexteSession);
  if (session === null) throw new Error("ContexteSession absent : composer l'application avec ses fournisseurs.");
  return session;
}

/** Session courante, avec un nouveau rendu à chaque ouverture ou fermeture (le jeton sert d'instantané stable). */
export function useSessionObservee(): Session {
  const session = useSession();
  useSyncExternalStore((ecouteur) => session.abonner(ecouteur), () => session.jeton());
  return session;
}
