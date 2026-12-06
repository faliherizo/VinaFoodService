import { keepPreviousData, skipToken, useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  AccuseAlerte, DenreeAlerte, FiltresAlertes, PageAlertes, ParametresAlertes, SaisieParametresAlertes,
} from "../../domaine/modele/Alerte";
import { clesPilotage } from "../cle/clesPilotage";
import { usePilotageGateway } from "./usePilotageGateway";

/** Texte minimal d'une recherche de denrée. */
const RECHERCHE_MIN = 2;

/** Page d'alertes (EF-47) ; la page précédente reste affichée pendant la lecture de la suivante. */
export function useAlertes(filtres: FiltresAlertes, page: number, taille: number): UseQueryResult<PageAlertes> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.pageAlertes(session.locataire(), filtres, page, taille),
    queryFn: () => gateway.alertes(filtres, page, taille), placeholderData: keepPreviousData });
}

/** Accusé d'une alerte ; toutes les lectures d'alertes du tenant sont relues. */
export function useAccuserAlerte(): UseMutationResult<void, Error, AccuseAlerte> {
  const gateway = usePilotageGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: (accuse: AccuseAlerte) => gateway.accuser(accuse),
    onSuccess: () => client.invalidateQueries({ queryKey: clesPilotage.alertes(session.locataire()) }) });
}

export function useParametresAlertes(): UseQueryResult<ParametresAlertes> {
  const gateway = usePilotageGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPilotage.parametresAlertes(session.locataire()), queryFn: () => gateway.parametresAlertes() });
}

interface Remplacement {
  readonly saisie: SaisieParametresAlertes;
  readonly version: number;
}

/** Remplacement des paramètres ; paramètres et alertes du tenant sont relus. */
export function useRemplacerParametresAlertes(): UseMutationResult<void, Error, Remplacement> {
  const gateway = usePilotageGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ saisie, version }: Remplacement) => gateway.remplacerParametresAlertes(saisie, version),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: clesPilotage.parametresAlertes(session.locataire()) });
      await client.invalidateQueries({ queryKey: clesPilotage.alertes(session.locataire()) });
    } });
}

/** Denrées proposées pour un niveau critique ; rien n'est demandé sous deux caractères. */
export function useDenreesAlertes(texte: string): UseQueryResult<readonly DenreeAlerte[]> {
  const gateway = usePilotageGateway();
  const session = useSession();
  const cherche = texte.trim();
  return useQuery({ queryKey: clesPilotage.denreesAlertes(session.locataire(), cherche),
    queryFn: cherche.length < RECHERCHE_MIN ? skipToken : () => gateway.denreesAlertes(cherche) });
}
