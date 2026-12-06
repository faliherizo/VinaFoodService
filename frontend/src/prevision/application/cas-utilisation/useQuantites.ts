import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { DemandeQuantites, ParametresQuantites, QuantitesRepas, ReglageQuantites } from "../../domaine/modele/Quantites";
import { clesPrevision } from "../cle/clesPrevision";
import { usePresencesGateway } from "./usePresencesGateway";

/** Quantités recommandées des mets d'un repas (EF-25) ; rien n'est demandé tant que le site et le repas ne sont pas choisis. */
export function useQuantites(demande: DemandeQuantites): UseQueryResult<QuantitesRepas> {
  const gateway = usePresencesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPrevision.quantite(session.locataire(), demande), queryFn: () => gateway.lireQuantites(demande),
    enabled: demande.siteId !== "" && demande.typeRepasId !== "" });
}

/** Paramètres des quantités du tenant et leur version. */
export function useParametresQuantites(): UseQueryResult<ParametresQuantites> {
  const gateway = usePresencesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPrevision.parametresQuantites(session.locataire()), queryFn: () => gateway.lireParametresQuantites() });
}

/** Remplace les paramètres sur la version lue, puis invalide les paramètres et les quantités du tenant. */
export function useRemplacerParametresQuantites(): UseMutationResult<void, Error,
  { readonly reglage: ReglageQuantites; readonly version: number }> {
  const gateway = usePresencesGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ reglage, version }) => gateway.remplacerParametresQuantites(reglage, version),
    onSuccess: async () => {
      await Promise.all([client.invalidateQueries({ queryKey: clesPrevision.parametresQuantites(session.locataire()) }),
        client.invalidateQueries({ queryKey: clesPrevision.quantites(session.locataire()) })]);
    } });
}

/** Relit la version courante des paramètres (après un conflit), sans effacer la saisie. */
export function useRechargerParametresQuantites(): UseMutationResult<ParametresQuantites, Error, void> {
  const gateway = usePresencesGateway();
  return useMutation({ mutationFn: () => gateway.lireParametresQuantites() });
}
