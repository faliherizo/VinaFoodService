import { keepPreviousData, useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FiltresAnomalies, PageAnomalies, TraitementAnomalie } from "../../domaine/modele/Anomalie";
import { clesPilotage } from "../cle/clesPilotage";
import { usePilotageGateway } from "./usePilotageGateway";

/** Page d'anomalies (EF-63) ; la page précédente reste affichée pendant la lecture de la suivante. */
export function useAnomalies(filtres: FiltresAnomalies, page: number, taille: number): UseQueryResult<PageAnomalies> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.pageAnomalies(session.locataire(), filtres, page, taille),
    queryFn: () => gateway.anomalies(filtres, page, taille), placeholderData: keepPreviousData });
}

/** Traitement d'une anomalie ; les anomalies et les alertes du tenant sont relues (une anomalie traitée n'alerte plus). */
export function useTraiterAnomalie(): UseMutationResult<void, Error, TraitementAnomalie> {
  const gateway = usePilotageGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: (traitement: TraitementAnomalie) => gateway.traiterAnomalie(traitement),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: clesPilotage.anomalies(session.locataire()) });
      await client.invalidateQueries({ queryKey: clesPilotage.alertes(session.locataire()) });
    } });
}
