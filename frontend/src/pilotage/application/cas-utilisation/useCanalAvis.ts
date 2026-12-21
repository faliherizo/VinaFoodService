import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { CanalAvis, ChoixCanalAvis, PlafondCourriels } from "../../domaine/modele/Alerte";
import { clesPilotage } from "../cle/clesPilotage";
import { usePilotageGateway } from "./usePilotageGateway";

/** Canal de mes avis : adresse de mon compte, consentement au résumé par courriel, langue (VF-59). */
export function useCanalAvis(): UseQueryResult<CanalAvis> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.canalAvis(session.locataire()), queryFn: () => gateway.canalAvis() });
}

/** Consentement donné ou retiré ; le canal est relu ensuite. */
export function useChoisirCanalAvis(): UseMutationResult<void, Error, ChoixCanalAvis> {
  const gateway = usePilotageGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: (choix: ChoixCanalAvis) => gateway.choisirCanalAvis(choix),
    onSuccess: () => client.invalidateQueries({ queryKey: clesPilotage.canalAvis(session.locataire()) }) });
}

/** Plafond quotidien des courriels d'avis du tenant (VF-59). */
export function usePlafondCourriels(): UseQueryResult<PlafondCourriels> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.plafondCourriels(session.locataire()), queryFn: () => gateway.plafondCourriels() });
}

export function useFixerPlafondCourriels(): UseMutationResult<void, Error, number> {
  const gateway = usePilotageGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: (plafond: number) => gateway.fixerPlafondCourriels(plafond),
    onSuccess: () => client.invalidateQueries({ queryKey: clesPilotage.plafondCourriels(session.locataire()) }) });
}
