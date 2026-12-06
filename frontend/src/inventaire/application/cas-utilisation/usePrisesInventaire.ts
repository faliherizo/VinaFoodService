import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { LignePrise, PageListe, Prise, PriseResume, SaisieComptage } from "../../domaine/modele/Inventaire";
import { clesInventaire } from "../cle/clesInventaire";
import { useInventaireGateway } from "./useInventaireGateway";

export function usePrises(siteId: string, page: number): UseQueryResult<PageListe<PriseResume>> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.prises(session.locataire(), siteId, page), queryFn: () => gateway.listerPrises(siteId, page) });
}

export function usePrise(priseId: string): UseQueryResult<Prise> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.prise(session.locataire(), priseId), queryFn: () => gateway.lirePrise(priseId) });
}

export function useLignesPrise(priseId: string, page: number): UseQueryResult<PageListe<LignePrise>> {
  const gateway = useInventaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesInventaire.lignes(session.locataire(), priseId, page), queryFn: () => gateway.listerLignes(priseId, page) });
}

interface Commencement {
  readonly siteId: string;
  readonly periodiciteId: string;
}

/** Commence une prise ; rend son identifiant, puis relit l'inventaire du site (sa prise en cours). */
export function useCommencerPrise(): UseMutationResult<string, Error, Commencement> {
  const gateway = useInventaireGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ siteId, periodiciteId }: Commencement) => gateway.commencerPrise(siteId, periodiciteId),
    onSuccess: (_id, { siteId }) => client.invalidateQueries({ queryKey: clesInventaire.site(session.locataire(), siteId) }) });
}

interface Comptage {
  readonly denreeId: string;
  readonly saisie: SaisieComptage;
}

/** Compte un article de la prise ; relit la prise (sa progression) sans relire la page des lignes, que la réponse suffit à décrire. */
export function useCompter(priseId: string): UseMutationResult<LignePrise, Error, Comptage> {
  const gateway = useInventaireGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ denreeId, saisie }: Comptage) => gateway.compter(priseId, denreeId, saisie),
    onSuccess: () => client.invalidateQueries({ queryKey: clesInventaire.prise(session.locataire(), priseId), exact: true }) });
}

/** Termine la prise : ses écarts deviennent des ajustements ; tout l'inventaire du tenant est relu. */
export function useTerminerPrise(priseId: string): UseMutationResult<Prise, Error, void> {
  const gateway = useInventaireGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: () => gateway.terminerPrise(priseId),
    onSuccess: () => client.invalidateQueries({ queryKey: clesInventaire.tout(session.locataire()) }) });
}
