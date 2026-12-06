import { keepPreviousData, useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { CriteresJournal, EntreeJournal, Page, VerificationChaine, VersionJournal } from "../../domaine/modele/Journal";
import type { CriteresSaisies, TraceSaisie } from "../../domaine/modele/Saisies";
import { clesAudit } from "../cle/clesAudit";
import { useAuditGateway } from "./useAuditGateway";

export function useJournal(criteres: CriteresJournal, page: number): UseQueryResult<Page<EntreeJournal>> {
  const gateway = useAuditGateway();
  const session = useSession();
  return useQuery({ queryKey: clesAudit.journal(session.locataire(), criteres, page), queryFn: () => gateway.lister(criteres, page) });
}

export function useVersions(famille: string, objet: string, page: number): UseQueryResult<Page<VersionJournal>> {
  const gateway = useAuditGateway();
  const session = useSession();
  return useQuery({ queryKey: clesAudit.versions(session.locataire(), famille, objet, page), queryFn: () => gateway.versions(famille, objet, page) });
}

/** Vérification de la chaîne, lancée à la demande seulement (parcours de tout le journal). */
export function useVerification(demandee: boolean): UseQueryResult<VerificationChaine> {
  const gateway = useAuditGateway();
  const session = useSession();
  return useQuery({ queryKey: clesAudit.verification(session.locataire()), queryFn: () => gateway.verifier(), enabled: demandee });
}

/** Page du journal des saisies (EF-62) ; la page précédente reste affichée pendant la lecture de la suivante. */
export function useSaisies(criteres: CriteresSaisies, page: number, taille: number): UseQueryResult<Page<TraceSaisie>> {
  const gateway = useAuditGateway();
  const session = useSession();
  return useQuery({ queryKey: clesAudit.saisies(session.locataire(), criteres, page, taille), queryFn: () => gateway.saisies(criteres, page, taille),
    placeholderData: keepPreviousData });
}
