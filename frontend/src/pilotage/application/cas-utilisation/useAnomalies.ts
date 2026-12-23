import { keepPreviousData, useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type {
  FiltresAnomalies, PageAnomalies, ParametresAnomalies, SaisieParametresAnomalies, TraitementAnomalie,
} from "../../domaine/modele/Anomalie";
import { clesPilotage } from "../cle/clesPilotage";
import { usePilotageGateway } from "./usePilotageGateway";

/** Page d'anomalies (EF-63) ; la page précédente reste affichée pendant la lecture de la suivante. */
export function useAnomalies(filtres: FiltresAnomalies, page: number, taille: number): UseQueryResult<PageAnomalies> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.pageAnomalies(session.locataire(), filtres, page, taille),
    queryFn: () => gateway.anomalies(filtres, page, taille), placeholderData: keepPreviousData });
}

/** Export CSV des anomalies filtrées (VF-83), téléchargé par requête authentifiée ; rien n'est mis en cache. */
export function useExporterAnomalies(): UseMutationResult<FichierTelecharge, Error, FiltresAnomalies> {
  const gateway = usePilotageGateway();
  return useMutation({ mutationFn: (filtres: FiltresAnomalies) => gateway.exporterAnomalies(filtres) });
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

/** Paramètres de la détection d'anomalies du tenant (VF-39 ; EF-63). */
export function useParametresAnomalies(): UseQueryResult<ParametresAnomalies> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.parametresAnomalies(session.locataire()), queryFn: () => gateway.parametresAnomalies() });
}

interface Remplacement {
  readonly saisie: SaisieParametresAnomalies;
  readonly version: number;
}

/** Remplacement des paramètres ; ils sont relus, et les anomalies avec eux (un seuil change ce qui est détecté). */
export function useRemplacerParametresAnomalies(): UseMutationResult<void, Error, Remplacement> {
  const gateway = usePilotageGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ saisie, version }: Remplacement) => gateway.remplacerParametresAnomalies(saisie, version),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: clesPilotage.parametresAnomalies(session.locataire()) });
      await client.invalidateQueries({ queryKey: clesPilotage.anomalies(session.locataire()) });
    } });
}
