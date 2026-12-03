import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  ContenuArchive, Disposition, DocumentArchive, DureesRetention, PageListe, PagePurges,
} from "../../domaine/modele/Retention";
import { clesRetention } from "../cle/clesRetention";
import { useRetentionGateway } from "./useRetentionGateway";

/** Durées actives et d'archivage saisies ensemble. */
export interface SaisieDurees {
  readonly durees: Readonly<Record<string, number>>;
  readonly archivages: Readonly<Record<string, number>>;
}

/** Toute écriture invalide les lectures du module pour ce tenant (durées, registre, dispositions, archive). */
function useInvalidation(): () => Promise<void> {
  const client = useQueryClient();
  const session = useSession();
  return () => client.invalidateQueries({ queryKey: clesRetention.tout(session.locataire()) });
}

export function useDureesRetention(): UseQueryResult<DureesRetention> {
  const gateway = useRetentionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRetention.durees(session.locataire()), queryFn: () => gateway.lireDurees() });
}

export function useRegistrePurges(page: number): UseQueryResult<PagePurges> {
  const gateway = useRetentionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRetention.purges(session.locataire(), page), queryFn: () => gateway.listerPurges(page) });
}

export function useDispositions(page: number): UseQueryResult<PageListe<Disposition>> {
  const gateway = useRetentionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRetention.dispositions(session.locataire(), page), queryFn: () => gateway.listerDispositions(page) });
}

export function useArchives(categorie: string, page: number): UseQueryResult<PageListe<DocumentArchive>> {
  const gateway = useRetentionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRetention.archives(session.locataire(), categorie, page),
    queryFn: () => gateway.listerArchives(categorie, page) });
}

export function useContenuArchive(document: string): UseQueryResult<ContenuArchive> {
  const gateway = useRetentionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRetention.archive(session.locataire(), document), queryFn: () => gateway.consulterArchive(document) });
}

export function useDefinirDurees(): UseMutationResult<void, Error, SaisieDurees> {
  const gateway = useRetentionGateway();
  return useMutation({ mutationFn: (saisie: SaisieDurees) => gateway.definirDurees(saisie.durees, saisie.archivages),
    onSuccess: useInvalidation() });
}

export function useDemanderDisposition(): UseMutationResult<string, Error, string> {
  const gateway = useRetentionGateway();
  return useMutation({ mutationFn: (categorie: string) => gateway.demanderDisposition(categorie), onSuccess: useInvalidation() });
}

export function useApprouverDisposition(): UseMutationResult<number, Error, string> {
  const gateway = useRetentionGateway();
  return useMutation({ mutationFn: (disposition: string) => gateway.approuverDisposition(disposition), onSuccess: useInvalidation() });
}
