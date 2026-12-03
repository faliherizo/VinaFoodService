import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { DemandeExportJournal } from "../../domaine/modele/Journal";
import { clesAudit } from "../cle/clesAudit";
import { useAuditGateway } from "./useAuditGateway";

/** L'export est lui-même journalisé : le journal affiché est relu ensuite. */
export function useExporterJournal(): UseMutationResult<FichierTelecharge, Error, DemandeExportJournal> {
  const gateway = useAuditGateway();
  const client = useQueryClient();
  const session = useSession();
  return useMutation({ mutationFn: (demande: DemandeExportJournal) => gateway.exporter(demande),
    onSuccess: () => client.invalidateQueries({ queryKey: clesAudit.tout(session.locataire()) }) });
}
