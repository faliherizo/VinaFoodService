import { useMutation, useQuery, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useEffect, useSyncExternalStore } from "react";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { ChoixConflit, EtatSynchronisation, SiteSynchronisable } from "../../domaine/modele/Synchronisation";
import { useFileSynchronisation, type CompteSaisi, type ConstatSaisi } from "./useFileSynchronisation";

/** État partagé de la file (bandeau, écran) ; chaque changement rend de nouveau les abonnés. */
export function useEtatSynchronisation(): EtatSynchronisation {
  const file = useFileSynchronisation();
  return useSyncExternalStore(file.abonner, file.instantane);
}

/**
 * Cycle de la file calé sur la session : ouverte au montage, fermée à la fermeture de la session (déconnexion ou expiration), où
 * le stockage du tenant est effacé s'il ne garde aucune saisie à rejouer. Le démontage seul ne ferme rien.
 */
export function useCycleSynchronisation(): void {
  const file = useFileSynchronisation();
  const session = useSession();
  useEffect(() => {
    void file.demarrer();
    return session.abonner(() => { void (session.estOuverte() ? file.demarrer() : file.fermer()); });
  }, [file, session]);
}

/** Sites dont la personne peut télécharger les données ; clé préfixée du tenant. */
export function useSitesSynchronisation(): UseQueryResult<readonly SiteSynchronisable[]> {
  const file = useFileSynchronisation();
  const session = useSession();
  return useQuery({ queryKey: ["synchronisation", session.locataire(), "sites"], queryFn: () => file.sites() });
}

/** Télécharge les données d'un site (en ligne). */
export function useTelechargerSite(): UseMutationResult<void, Error, string> {
  const file = useFileSynchronisation();
  return useMutation({ mutationFn: (siteId: string) => file.telecharger(siteId) });
}

/** Rejoue tout de suite les saisies en attente (« Synchroniser », « Réessayer »). */
export function useSynchroniser(): UseMutationResult<void, Error, void> {
  const file = useFileSynchronisation();
  return useMutation({ mutationFn: () => file.synchroniser() });
}

export function useSaisirConstat(): UseMutationResult<void, Error, { readonly constat: ConstatSaisi; readonly designation: string }> {
  const file = useFileSynchronisation();
  return useMutation({ mutationFn: ({ constat, designation }) => file.saisirConstat(constat, designation) });
}

export function useSaisirCompte(): UseMutationResult<void, Error, { readonly compte: CompteSaisi; readonly designation: string }> {
  const file = useFileSynchronisation();
  return useMutation({ mutationFn: ({ compte, designation }) => file.saisirCompte(compte, designation) });
}

export function useResoudreConflit(): UseMutationResult<void, Error, { readonly operationId: string; readonly choix: ChoixConflit }> {
  const file = useFileSynchronisation();
  return useMutation({ mutationFn: ({ operationId, choix }) => file.resoudre(operationId, choix) });
}

export function useRetirerSaisie(): UseMutationResult<void, Error, string> {
  const file = useFileSynchronisation();
  return useMutation({ mutationFn: (operationId: string) => file.retirer(operationId) });
}
