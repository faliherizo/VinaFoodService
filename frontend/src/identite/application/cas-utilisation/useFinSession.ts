import { useQueryClient } from "@tanstack/react-query";
import { useCallback } from "react";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import { estSessionLocale } from "../../domaine/regle/sessionLocale";
import { useConnexionLocaleGateway } from "./useConnexionLocaleGateway";
import { useFournisseurIdentite } from "./useFournisseurIdentite";

/**
 * Déconnexion volontaire (MT-02 ter, règle 5) : une session locale est d'abord fermée côté serveur (VM-02, ADR 0039), pour que son
 * jeton, même copié, ne vaille plus rien ; un échec de cette fermeture n'empêche jamais de quitter. Puis la session de l'onglet est
 * fermée et les données en cache oubliées.
 */
export function useDeconnecter(): () => Promise<void> {
  const session = useSession();
  const connexionLocale = useConnexionLocaleGateway();
  const requetes = useQueryClient();
  return useCallback(async () => {
    if (estSessionLocale(session.jeton())) await connexionLocale.fermerSessions().catch(() => undefined);
    requetes.removeQueries();
    session.fermer("deconnexion");
  }, [session, connexionLocale, requetes]);
}

/**
 * Renouvellement du jeton à l'approche de son échéance (B.8.3) : par l'API de la plateforme pour une session locale, par le
 * fournisseur d'identité sinon ; `null` si le renouvellement est refusé (la session expirera alors d'elle-même).
 */
export function useRenouvelerJeton(): (jeton: string) => Promise<string | null> {
  const connexionLocale = useConnexionLocaleGateway();
  const fournisseur = useFournisseurIdentite();
  return useCallback((jeton: string) => (estSessionLocale(jeton)
    ? connexionLocale.renouvelerSession().catch(() => null) : fournisseur.renouveler()), [connexionLocale, fournisseur]);
}
