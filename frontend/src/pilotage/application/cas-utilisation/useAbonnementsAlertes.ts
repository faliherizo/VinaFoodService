import { keepPreviousData, useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { AbonnementsRoles, CibleAbonnement, MesAbonnements, PageAvis } from "../../domaine/modele/Alerte";
import { clesPilotage } from "../cle/clesPilotage";
import { usePilotageGateway } from "./usePilotageGateway";

/** Mon abonnement aux alertes et ce que je peux suivre (VF-50). */
export function useMesAbonnements(): UseQueryResult<MesAbonnements> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.mesAbonnements(session.locataire()), queryFn: () => gateway.mesAbonnements() });
}

export function useRemplacerMesAbonnements(): UseMutationResult<void, Error, readonly CibleAbonnement[]> {
  const gateway = usePilotageGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: (cibles: readonly CibleAbonnement[]) => gateway.remplacerMesAbonnements(cibles),
    onSuccess: () => client.invalidateQueries({ queryKey: clesPilotage.mesAbonnements(session.locataire()) }) });
}

export function useAbonnementsRoles(): UseQueryResult<AbonnementsRoles> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.abonnementsRoles(session.locataire()), queryFn: () => gateway.abonnementsRoles() });
}

interface AbonnementRole {
  readonly roleId: string;
  readonly cibles: readonly CibleAbonnement[];
}

export function useRemplacerAbonnementsRole(): UseMutationResult<void, Error, AbonnementRole> {
  const gateway = usePilotageGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ roleId, cibles }: AbonnementRole) => gateway.remplacerAbonnementsRole(roleId, cibles),
    onSuccess: () => client.invalidateQueries({ queryKey: clesPilotage.abonnementsRoles(session.locataire()) }) });
}

/** Mes avis d'alertes ; la page précédente reste affichée pendant la lecture de la suivante. */
export function useMesAvis(page: number, taille: number): UseQueryResult<PageAvis> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.pageAvis(session.locataire(), page, taille), queryFn: () => gateway.mesAvis(page, taille),
    placeholderData: keepPreviousData });
}

/** Relecture du compteur de l'en-tête : une minute, page visible seulement (budget de l'API, ADR 0184). */
export const RELECTURE_COMPTEUR_AVIS_MS = 60_000;

/**
 * Nombre de mes avis non lus, pour l'en-tête (VF-56) : clé préfixée du tenant, sous celle des avis ; relu après chaque
 * « Marquer comme lu » (invalidation du préfixe) et chaque minute tant que la page est visible.
 */
export function useAvisNonLus(): UseQueryResult<number> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.avisNonLus(session.locataire()), queryFn: () => gateway.avisNonLus(),
    refetchInterval: RELECTURE_COMPTEUR_AVIS_MS, staleTime: RELECTURE_COMPTEUR_AVIS_MS / 2 });
}

export function useMarquerAvisLu(): UseMutationResult<void, Error, string> {
  const gateway = usePilotageGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: (id: string) => gateway.marquerAvisLu(id),
    onSuccess: () => client.invalidateQueries({ queryKey: clesPilotage.avis(session.locataire()) }) });
}
