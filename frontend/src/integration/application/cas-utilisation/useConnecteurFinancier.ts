import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { ResultatTirage } from "../../domaine/modele/Echanges";
import type {
  ChargementComptable, ConnecteurFinancier, Correspondance, EnvoiComptable, EtatEnvoiComptable, LigneRejetee, ObjetInterne, PageListe,
  ProfilOData, ReglageFinancier, TypeChargement, TypeCorrespondance,
} from "../../domaine/modele/ConnecteurFinancier";
import { clesConnecteurFinancier as cles } from "../cle/clesConnecteurFinancier";
import { useConnecteurFinancierGateway } from "./useConnecteurFinancierGateway";

export function useConnecteurFinancier(): UseQueryResult<ConnecteurFinancier | null> {
  const gateway = useConnecteurFinancierGateway();
  const session = useSession();
  return useQuery({ queryKey: cles.connecteur(session.locataire()), queryFn: () => gateway.lireConnecteur() });
}

export function useProtocolesComptables(): UseQueryResult<readonly string[]> {
  const gateway = useConnecteurFinancierGateway();
  const session = useSession();
  return useQuery({ queryKey: cles.protocoles(session.locataire()), queryFn: () => gateway.listerProtocoles() });
}

export function useProfilOData(): UseQueryResult<ProfilOData> {
  const gateway = useConnecteurFinancierGateway();
  const session = useSession();
  return useQuery({ queryKey: cles.profil(session.locataire()), queryFn: () => gateway.lireProfilOData() });
}

export function useCorrespondances(type: TypeCorrespondance | "", page: number): UseQueryResult<PageListe<Correspondance>> {
  const gateway = useConnecteurFinancierGateway();
  const session = useSession();
  return useQuery({ queryKey: cles.correspondances(session.locataire(), type, page),
    queryFn: () => gateway.listerCorrespondances(type, page) });
}

export function useObjetsInternes(type: TypeCorrespondance): UseQueryResult<readonly ObjetInterne[]> {
  const gateway = useConnecteurFinancierGateway();
  const session = useSession();
  return useQuery({ queryKey: cles.objets(session.locataire(), type), queryFn: () => gateway.listerObjets(type) });
}

export function useEnvoisComptables(etat: EtatEnvoiComptable | "", page: number): UseQueryResult<PageListe<EnvoiComptable>> {
  const gateway = useConnecteurFinancierGateway();
  const session = useSession();
  return useQuery({ queryKey: cles.envois(session.locataire(), etat, page), queryFn: () => gateway.listerEnvois(etat, page) });
}

export function useChargementsComptables(page: number): UseQueryResult<PageListe<ChargementComptable>> {
  const gateway = useConnecteurFinancierGateway();
  const session = useSession();
  return useQuery({ queryKey: cles.chargements(session.locataire(), page), queryFn: () => gateway.listerChargements(page) });
}

export function useRejets(chargement: string, page: number): UseQueryResult<PageListe<LigneRejetee>> {
  const gateway = useConnecteurFinancierGateway();
  const session = useSession();
  return useQuery({ queryKey: cles.rejets(session.locataire(), chargement, page), queryFn: () => gateway.listerRejets(chargement, page) });
}

/** Invalide toutes les données du connecteur financier du tenant : un réglage, un chargement ou une relance les change toutes. */
function useRecharger(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: cles.tout(session.locataire()) });
}

export interface ReglageFinancierVersionne {
  readonly reglage: ReglageFinancier;
  readonly version: number;
}

export function useReglerConnecteurFinancier(): UseMutationResult<ConnecteurFinancier, Error, ReglageFinancierVersionne> {
  const gateway = useConnecteurFinancierGateway();
  const recharger = useRecharger();
  return useMutation({ mutationFn: ({ reglage, version }: ReglageFinancierVersionne) => gateway.regler(reglage, version),
    onSuccess: recharger });
}

export function useTesterConnecteurFinancier(): UseMutationResult<ResultatTirage, Error, void> {
  const gateway = useConnecteurFinancierGateway();
  const recharger = useRecharger();
  return useMutation({ mutationFn: () => gateway.tester(), onSuccess: recharger });
}

export function useChargerDonneesComptables(): UseMutationResult<ChargementComptable, Error, { readonly type: TypeChargement;
  readonly complet: boolean }> {
  const gateway = useConnecteurFinancierGateway();
  const recharger = useRecharger();
  return useMutation({ mutationFn: ({ type, complet }) => gateway.charger(type, complet), onSuccess: recharger });
}

export function useDefinirCorrespondance(): UseMutationResult<void, Error, Correspondance> {
  const gateway = useConnecteurFinancierGateway();
  const recharger = useRecharger();
  return useMutation({ mutationFn: (correspondance: Correspondance) => gateway.definirCorrespondance(correspondance),
    onSuccess: recharger });
}

export function useRetirerCorrespondance(): UseMutationResult<void, Error, Correspondance> {
  const gateway = useConnecteurFinancierGateway();
  const recharger = useRecharger();
  return useMutation({ mutationFn: (correspondance: Correspondance) => gateway.retirerCorrespondance(correspondance.type,
    correspondance.code), onSuccess: recharger });
}

export function useRelancerEnvoiComptable(): UseMutationResult<void, Error, string> {
  const gateway = useConnecteurFinancierGateway();
  const recharger = useRecharger();
  return useMutation({ mutationFn: (id: string) => gateway.relancerEnvoi(id), onSuccess: recharger });
}

/** Remplace le profil OData sur la version lue ; le profil relu et l'essai suivant en dépendent. */
export function useRemplacerProfilOData(): UseMutationResult<ProfilOData, Error, ProfilOData> {
  const gateway = useConnecteurFinancierGateway();
  const recharger = useRecharger();
  return useMutation({ mutationFn: (profil: ProfilOData) => gateway.remplacerProfilOData(profil), onSuccess: recharger });
}
