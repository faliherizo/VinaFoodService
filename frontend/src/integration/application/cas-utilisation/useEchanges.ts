import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  AvisDetail, AvisLivraison, ConnecteurFournisseur, Echange, EnvoiBon, EtatEnvoi, FournisseurConnectable, HotesAutorises, PageListe,
  ReglageConnecteur, ResultatTirage,
} from "../../domaine/modele/Echanges";
import { clesEchanges } from "../cle/clesEchanges";
import { useEchangesGateway } from "./useEchangesGateway";

export function useProtocoles(): UseQueryResult<readonly string[]> {
  const gateway = useEchangesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesEchanges.protocoles(session.locataire()), queryFn: () => gateway.listerProtocoles() });
}

export function useFournisseursConnectables(): UseQueryResult<readonly FournisseurConnectable[]> {
  const gateway = useEchangesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesEchanges.fournisseurs(session.locataire()), queryFn: () => gateway.listerFournisseurs() });
}

export function useHotes(): UseQueryResult<HotesAutorises> {
  const gateway = useEchangesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesEchanges.hotes(session.locataire()), queryFn: () => gateway.lireHotes() });
}

export function useConnecteurs(page: number): UseQueryResult<PageListe<ConnecteurFournisseur>> {
  const gateway = useEchangesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesEchanges.connecteurs(session.locataire(), page), queryFn: () => gateway.listerConnecteurs(page) });
}

export function useJournal(fournisseur: string, page: number): UseQueryResult<PageListe<Echange>> {
  const gateway = useEchangesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesEchanges.journal(session.locataire(), fournisseur, page),
    queryFn: () => gateway.listerEchanges(fournisseur, page) });
}

export function useEnvois(etat: EtatEnvoi | "", page: number): UseQueryResult<PageListe<EnvoiBon>> {
  const gateway = useEchangesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesEchanges.envois(session.locataire(), etat, page), queryFn: () => gateway.listerEnvois(etat, page) });
}

export function useAvis(commande: string, page: number): UseQueryResult<PageListe<AvisLivraison>> {
  const gateway = useEchangesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesEchanges.avis(session.locataire(), commande, page), queryFn: () => gateway.listerAvis(commande, page) });
}

export function useDetailAvis(id: string): UseQueryResult<AvisDetail> {
  const gateway = useEchangesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesEchanges.detailAvis(session.locataire(), id), queryFn: () => gateway.lireAvis(id) });
}

/** Invalide toutes les données d'échanges du tenant : un réglage, un tirage ou une relance change santé, journal et envois. */
function useRechargerEchanges(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesEchanges.tout(session.locataire()) });
}

export interface HotesVersionnes {
  readonly hotes: readonly string[];
  readonly version: number;
}

export function useDefinirHotes(): UseMutationResult<HotesAutorises, Error, HotesVersionnes> {
  const gateway = useEchangesGateway();
  const recharger = useRechargerEchanges();
  return useMutation({ mutationFn: ({ hotes, version }: HotesVersionnes) => gateway.definirHotes(hotes, version), onSuccess: recharger });
}

export interface ReglageVersionne {
  readonly fournisseur: string;
  readonly reglage: ReglageConnecteur;
  readonly version: number;
}

export function useReglerConnecteur(): UseMutationResult<ConnecteurFournisseur, Error, ReglageVersionne> {
  const gateway = useEchangesGateway();
  const recharger = useRechargerEchanges();
  return useMutation({ mutationFn: ({ fournisseur, reglage, version }: ReglageVersionne) =>
    gateway.reglerConnecteur(fournisseur, reglage, version), onSuccess: recharger });
}

export function useTirerPrix(): UseMutationResult<ResultatTirage, Error, string> {
  const gateway = useEchangesGateway();
  const recharger = useRechargerEchanges();
  return useMutation({ mutationFn: (fournisseur: string) => gateway.tirerPrix(fournisseur), onSuccess: recharger });
}

export function useTesterConnecteur(): UseMutationResult<ResultatTirage, Error, string> {
  const gateway = useEchangesGateway();
  const recharger = useRechargerEchanges();
  return useMutation({ mutationFn: (fournisseur: string) => gateway.tester(fournisseur), onSuccess: recharger });
}

export function useRelancerEnvoi(): UseMutationResult<void, Error, string> {
  const gateway = useEchangesGateway();
  const recharger = useRechargerEchanges();
  return useMutation({ mutationFn: (id: string) => gateway.relancerEnvoi(id), onSuccess: recharger });
}
