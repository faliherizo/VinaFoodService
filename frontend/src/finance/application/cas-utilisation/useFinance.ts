import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  DetailTransfert, LotTransfert, ObjetTransferable, PageListe, ParametresFinance, ReferencesFinance, SaisieReception, SaisieTransfert, SensTransferts,
  Transfert, TransfertCree,
} from "../../domaine/modele/Finance";
import { clesFinance } from "../cle/clesFinance";
import { useFinanceGateway } from "./useFinanceGateway";

/** Texte minimal d'une recherche de denrée (le serveur refuse en deçà). */
const RECHERCHE_MINIMALE = 2;

/** Référentiels, sites de la portée et seuil d'approbation du tenant. */
export function useReferencesFinance(): UseQueryResult<ReferencesFinance> {
  const gateway = useFinanceGateway();
  const session = useSession();
  return useQuery({ queryKey: clesFinance.references(session.locataire()), queryFn: () => gateway.lireReferences() });
}

/** Denrées actives dont le nom contient le texte ; aucune demande sous deux caractères. */
export function useDenreesFinance(texte: string): UseQueryResult<readonly ObjetTransferable[]> {
  const gateway = useFinanceGateway();
  const session = useSession();
  const recherche = texte.trim();
  return useQuery({ queryKey: clesFinance.denrees(session.locataire(), recherche), queryFn: () => gateway.rechercherDenrees(recherche),
    enabled: recherche.length >= RECHERCHE_MINIMALE });
}

/** Mets actifs du bottin, par page (production centralisée). */
export function useMetsFinance(page: number, actif: boolean): UseQueryResult<PageListe<ObjetTransferable>> {
  const gateway = useFinanceGateway();
  const session = useSession();
  return useQuery({ queryKey: clesFinance.mets(session.locataire(), page), queryFn: () => gateway.listerMets(page), enabled: actif });
}

/** Transferts d'un site selon l'onglet, par page ; rien n'est demandé sans site. */
export function useTransferts(siteId: string, sens: SensTransferts, page: number, actif = true): UseQueryResult<PageListe<Transfert>> {
  const gateway = useFinanceGateway();
  const session = useSession();
  return useQuery({ queryKey: clesFinance.transferts(session.locataire(), siteId, sens, page),
    queryFn: () => gateway.listerTransferts(siteId, sens, page), enabled: actif && siteId !== "" });
}

/** Un transfert, ses lignes, ses actes et sa version. */
export function useTransfert(id: string): UseQueryResult<DetailTransfert> {
  const gateway = useFinanceGateway();
  const session = useSession();
  return useQuery({ queryKey: clesFinance.transfert(session.locataire(), id), queryFn: () => gateway.lireTransfert(id) });
}

/** Seuil d'approbation du tenant et sa version. */
export function useParametresFinance(): UseQueryResult<ParametresFinance> {
  const gateway = useFinanceGateway();
  const session = useSession();
  return useQuery({ queryKey: clesFinance.parametres(session.locataire()), queryFn: () => gateway.lireParametres() });
}

/** Toute écriture change les listes, les détails et le seuil affiché : tout le module du tenant est relu. */
function useRelireFinance(): () => Promise<void> {
  const client = useQueryClient();
  const session = useSession();
  return () => client.invalidateQueries({ queryKey: clesFinance.tout(session.locataire()) });
}

export function useEnvoyerTransfert(): UseMutationResult<TransfertCree, Error, SaisieTransfert> {
  const gateway = useFinanceGateway();
  const relire = useRelireFinance();
  return useMutation({ mutationFn: (saisie: SaisieTransfert) => gateway.envoyer(saisie), onSuccess: relire });
}

interface Decision {
  readonly id: string;
  readonly version: number;
  /** Absent : approbation ; présent : refus motivé. */
  readonly motifRefus?: string;
}

export function useDeciderTransfert(): UseMutationResult<void, Error, Decision> {
  const gateway = useFinanceGateway();
  const relire = useRelireFinance();
  return useMutation({ mutationFn: ({ id, version, motifRefus }: Decision) => (motifRefus === undefined ? gateway.approuver(id, version)
    : gateway.refuser(id, motifRefus, version)), onSuccess: relire });
}

interface Reception {
  readonly id: string;
  readonly version: number;
  readonly saisie: SaisieReception;
}

export function useRecevoirTransfert(): UseMutationResult<void, Error, Reception> {
  const gateway = useFinanceGateway();
  const relire = useRelireFinance();
  return useMutation({ mutationFn: ({ id, version, saisie }: Reception) => gateway.recevoir(id, saisie, version), onSuccess: relire });
}

/** Lots en stock d'une denrée au site émetteur (VF-58) ; rien n'est demandé sans site ni denrée. */
export function useLotsTransferables(siteId: string, denreeId: string, actif: boolean): UseQueryResult<readonly LotTransfert[]> {
  const gateway = useFinanceGateway();
  const session = useSession();
  return useQuery({ queryKey: clesFinance.lots(session.locataire(), siteId, denreeId), queryFn: () => gateway.listerLots(siteId, denreeId),
    enabled: actif && siteId !== "" && denreeId !== "" });
}

interface Annulation {
  readonly id: string;
  readonly version: number;
  readonly motif: string;
}

/** Annule un transfert en transit ou le refuse à l'arrivée (VF-58). */
export function useAnnulerTransfert(): UseMutationResult<void, Error, Annulation> {
  const gateway = useFinanceGateway();
  const relire = useRelireFinance();
  return useMutation({ mutationFn: ({ id, version, motif }: Annulation) => gateway.annuler(id, motif, version), onSuccess: relire });
}

export function useRemplacerParametresFinance(): UseMutationResult<void, Error, { readonly seuil: string; readonly version: number }> {
  const gateway = useFinanceGateway();
  const relire = useRelireFinance();
  return useMutation({ mutationFn: ({ seuil, version }) => gateway.remplacerParametres(seuil, version), onSuccess: relire });
}
