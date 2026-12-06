import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { LigneLot, LotReprise, NouveauLot, PageListe, StatutLigne, TypeReprise } from "../../domaine/modele/Reprise";
import { clesReprise } from "../cle/clesReprise";
import { useRepriseGateway } from "./useRepriseGateway";

export function useTypesReprise(): UseQueryResult<readonly TypeReprise[]> {
  const gateway = useRepriseGateway();
  const session = useSession();
  return useQuery({ queryKey: clesReprise.types(session.locataire()), queryFn: () => gateway.listerTypes() });
}

export function useLots(page: number): UseQueryResult<PageListe<LotReprise>> {
  const gateway = useRepriseGateway();
  const session = useSession();
  return useQuery({ queryKey: clesReprise.lots(session.locataire(), page), queryFn: () => gateway.listerLots(page) });
}

export function useLot(id: string): UseQueryResult<LotReprise> {
  const gateway = useRepriseGateway();
  const session = useSession();
  return useQuery({ queryKey: clesReprise.lot(session.locataire(), id), queryFn: () => gateway.lireLot(id) });
}

export function useLignesLot(id: string, statut: StatutLigne | "", page: number): UseQueryResult<PageListe<LigneLot>> {
  const gateway = useRepriseGateway();
  const session = useSession();
  return useQuery({ queryKey: clesReprise.lignes(session.locataire(), id, statut, page),
    queryFn: () => gateway.listerLignes(id, statut, page) });
}

/** Invalide toutes les données de reprise du tenant : un dépôt ou une application change la liste, le lot et ses lignes. */
export function useRechargerReprise(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesReprise.tout(session.locataire()) });
}

export function useDeposerLot(): UseMutationResult<LotReprise, Error, NouveauLot> {
  const gateway = useRepriseGateway();
  const recharger = useRechargerReprise();
  return useMutation({ mutationFn: (nouveau: NouveauLot) => gateway.deposerLot(nouveau), onSuccess: recharger });
}

/** Lot appliqué ou rejoué, sur la version lue. */
export interface LotVersionne {
  readonly id: string;
  readonly version: number;
}

export function useAppliquerLot(): UseMutationResult<LotReprise, Error, LotVersionne> {
  const gateway = useRepriseGateway();
  const recharger = useRechargerReprise();
  return useMutation({ mutationFn: ({ id, version }: LotVersionne) => gateway.appliquerLot(id, version), onSuccess: recharger });
}

/** Gabarit CSV d'un type, dans la langue de l'interface. */
export function useTelechargerGabarit(): UseMutationResult<FichierTelecharge, Error, string> {
  const gateway = useRepriseGateway();
  return useMutation({ mutationFn: (type: string) => gateway.telechargerGabarit(type) });
}

/** Rapport CSV d'un lot : une rangée par erreur, chaque ligne reprise y figure. */
export function useTelechargerRapport(): UseMutationResult<FichierTelecharge, Error, string> {
  const gateway = useRepriseGateway();
  return useMutation({ mutationFn: (id: string) => gateway.telechargerRapport(id) });
}
