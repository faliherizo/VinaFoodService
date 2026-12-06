import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  DemandePopularite, ParametresPopularite, PopulariteSite, ReglagePopularite,
} from "../../domaine/modele/Popularite";
import { clesPrevision } from "../cle/clesPrevision";
import { usePresencesGateway } from "./usePresencesGateway";

/** Popularité relative d'un repas d'un site (EF-23) ; rien n'est demandé tant que le site et le repas ne sont pas choisis. */
export function usePopularite(demande: DemandePopularite): UseQueryResult<PopulariteSite> {
  const gateway = usePresencesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPrevision.popularite(session.locataire(), demande), queryFn: () => gateway.lirePopularite(demande),
    enabled: demande.siteId !== "" && demande.typeRepasId !== "" });
}

/** Paramètres de la popularité du tenant et leur version. */
export function useParametresPopularite(): UseQueryResult<ParametresPopularite> {
  const gateway = usePresencesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPrevision.parametresPopularite(session.locataire()), queryFn: () => gateway.lireParametresPopularite() });
}

/** Remplace les paramètres sur la version lue, puis invalide les paramètres et les popularités du tenant. */
export function useRemplacerParametresPopularite(): UseMutationResult<void, Error,
  { readonly reglage: ReglagePopularite; readonly version: number }> {
  const gateway = usePresencesGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ reglage, version }) => gateway.remplacerParametresPopularite(reglage, version),
    onSuccess: async () => {
      await Promise.all([client.invalidateQueries({ queryKey: clesPrevision.parametresPopularite(session.locataire()) }),
        client.invalidateQueries({ queryKey: clesPrevision.popularites(session.locataire()) })]);
    } });
}

/** Relit la version courante des paramètres (après un conflit), sans effacer la saisie. */
export function useRechargerParametresPopularite(): UseMutationResult<ParametresPopularite, Error, void> {
  const gateway = usePresencesGateway();
  return useMutation({ mutationFn: () => gateway.lireParametresPopularite() });
}
