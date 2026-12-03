import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Session, TableauDeBord } from "../../domaine/modele/Session";
import { clesConfiguration } from "../cle/clesConfiguration";
import { useConfigurationGateway } from "./useConfigurationGateway";

/** Session du tenant ; jamais demandée pour un jeton de plateforme, qui n'a pas de tenant (ADR 0011). */
export function useSessionUtilisateur(): UseQueryResult<Session> {
  const gateway = useConfigurationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesConfiguration.session(session.locataire()), queryFn: () => gateway.lireSession(), staleTime: 60_000,
    enabled: session.portee() === "locataire" });
}

export function useTableauDeBord(): UseQueryResult<TableauDeBord> {
  const gateway = useConfigurationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesConfiguration.tableau(session.locataire()), queryFn: () => gateway.lireTableauDeBord() });
}

/** Composer le tableau de bord relit aussi la session (indicateurs visibles). */
export function useDefinirTableauDeBord(): UseMutationResult<void, Error, readonly string[]> {
  const gateway = useConfigurationGateway();
  const client = useQueryClient();
  const session = useSession();
  return useMutation({ mutationFn: (indicateurs: readonly string[]) => gateway.definirTableauDeBord(indicateurs),
    onSuccess: () => client.invalidateQueries({ queryKey: clesConfiguration.tout(session.locataire()) }) });
}
