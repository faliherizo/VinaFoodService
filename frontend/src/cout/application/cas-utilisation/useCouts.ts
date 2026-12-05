import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  Bornes, CoutRecette, FiltresCout, FournisseurSite, PageListe, ReferencesCout, SaisieBornes, Site,
} from "../../domaine/modele/Cout";
import { clesCout } from "../cle/clesCout";
import { useCoutGateway } from "./useCoutGateway";

export function useSitesCout(): UseQueryResult<readonly Site[]> {
  const gateway = useCoutGateway();
  const session = useSession();
  return useQuery({ queryKey: clesCout.sites(session.locataire()), queryFn: () => gateway.listerSites() });
}

export function useReferencesCout(): UseQueryResult<ReferencesCout> {
  const gateway = useCoutGateway();
  const session = useSession();
  return useQuery({ queryKey: clesCout.references(session.locataire()), queryFn: () => gateway.lireReferences() });
}

/** Fournisseurs qui desservent le site à la date ; rien n'est demandé sans site. */
export function useFournisseursSite(siteId: string, date: string): UseQueryResult<readonly FournisseurSite[]> {
  const gateway = useCoutGateway();
  const session = useSession();
  return useQuery({ queryKey: clesCout.fournisseurs(session.locataire(), siteId, date),
    queryFn: () => gateway.listerFournisseurs(siteId, date), enabled: siteId !== "" });
}

/** Page des coûts des recettes actives ; rien n'est demandé sans site. */
export function useCoutsRecettes(filtres: FiltresCout, page: number): UseQueryResult<PageListe<CoutRecette>> {
  const gateway = useCoutGateway();
  const session = useSession();
  return useQuery({ queryKey: clesCout.pageCouts(session.locataire(), filtres, page),
    queryFn: () => gateway.listerCouts(filtres, page), enabled: filtres.siteId !== "" });
}

export function useBornes(): UseQueryResult<readonly Bornes[]> {
  const gateway = useCoutGateway();
  const session = useSession();
  return useQuery({ queryKey: clesCout.bornes(session.locataire()), queryFn: () => gateway.listerBornes() });
}

/** « Recalculer » : relit les coûts et les fournisseurs du tenant (après un changement de prix ou de contrat). */
export function useRecalculer(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return async () => {
    await client.invalidateQueries({ queryKey: clesCout.couts(session.locataire()) });
    await client.invalidateQueries({ queryKey: clesCout.tousFournisseurs(session.locataire()) });
  };
}

interface RemplacementBornes {
  readonly typePlatId: string;
  readonly saisie: SaisieBornes;
  readonly version: number;
}

/** Remplace les bornes d'un type de plat, puis relit les bornes et les coûts (leur intervalle en dépend). */
export function useRemplacerBornes(): UseMutationResult<void, Error, RemplacementBornes> {
  const gateway = useCoutGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ typePlatId, saisie, version }: RemplacementBornes) => gateway.remplacerBornes(typePlatId, saisie, version),
    onSuccess: () => client.invalidateQueries({ queryKey: clesCout.tout(session.locataire()) }) });
}
