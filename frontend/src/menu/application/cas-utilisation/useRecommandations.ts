import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { PageListe } from "../../domaine/modele/Cycle";
import type { DecisionAPrendre, DecisionEnregistree, DemandeRecommandations, Recommandations } from "../../domaine/modele/Recommandation";
import { clesMenu } from "../cle/clesMenu";
import { useMenuGateway } from "./useMenuGateway";

/** Recommandations d'une stratégie pour le cycle ; rien n'est demandé tant qu'aucun cycle n'est choisi. */
export function useRecommandations(demande: DemandeRecommandations): UseQueryResult<Recommandations> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({
    queryKey: clesMenu.recommandations(session.locataire(), demande),
    queryFn: () => gateway.lireRecommandations(demande), enabled: demande.cycleId !== "", retry: false,
  });
}

/** Décisions enregistrées sur les recommandations du cycle, de la plus récente à la plus ancienne. */
export function useDecisionsRecommandation(cycle: string, page: number): UseQueryResult<PageListe<DecisionEnregistree>> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.decisions(session.locataire(), cycle, page), queryFn: () => gateway.listerDecisions(cycle, page),
    enabled: cycle !== "" });
}

/** Relit le cycle, ses recommandations et ses décisions (toutes rangées sous les cycles du tenant). */
export function useRecalculerRecommandations(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesMenu.cycles(session.locataire()) });
}

/** Accepte ou refuse une proposition sur la version lue, puis relit le cycle, ses recommandations et ses décisions. */
export function useDeciderRecommandation(): UseMutationResult<number, Error, DecisionAPrendre> {
  const gateway = useMenuGateway();
  const recalculer = useRecalculerRecommandations();
  return useMutation({ mutationFn: (decision: DecisionAPrendre) => gateway.deciderRecommandation(decision.demande.cycleId, decision),
    onSuccess: recalculer });
}
