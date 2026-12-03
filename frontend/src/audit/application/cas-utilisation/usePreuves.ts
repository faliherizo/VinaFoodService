import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { Page } from "../../domaine/modele/Journal";
import type { AttestationIsolement, Consultation, CriteresConsultations } from "../../domaine/modele/Preuves";
import { clesAudit } from "../cle/clesAudit";
import { useAuditGateway } from "./useAuditGateway";

export function useConsultations(criteres: CriteresConsultations, page: number): UseQueryResult<Page<Consultation>> {
  const gateway = useAuditGateway();
  const session = useSession();
  return useQuery({ queryKey: clesAudit.consultations(session.locataire(), criteres, page), queryFn: () => gateway.consultations(criteres, page) });
}

/** Attestation calculée à la demande seulement (inspection du catalogue de la base). */
export function useIsolement(demandee: boolean): UseQueryResult<AttestationIsolement> {
  const gateway = useAuditGateway();
  const session = useSession();
  return useQuery({ queryKey: clesAudit.isolement(session.locataire()), queryFn: () => gateway.isolement(), enabled: demandee });
}

/** Le dossier journalise l'export du journal de configuration : le journal est relu. */
export function useDossierPreuves(): UseMutationResult<FichierTelecharge, Error, { readonly debut: string; readonly fin: string }> {
  const gateway = useAuditGateway();
  const client = useQueryClient();
  const session = useSession();
  return useMutation({ mutationFn: ({ debut, fin }: { readonly debut: string; readonly fin: string }) => gateway.dossierPreuves(debut, fin),
    onSuccess: () => client.invalidateQueries({ queryKey: clesAudit.tout(session.locataire()) }) });
}
