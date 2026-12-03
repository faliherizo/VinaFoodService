import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { PageExports } from "../../domaine/modele/Export";
import { clesPortabilite } from "../cle/clesPortabilite";
import { usePortabiliteGateway } from "./usePortabiliteGateway";

export function useRegistreExports(page: number): UseQueryResult<PageExports> {
  const gateway = usePortabiliteGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPortabilite.exports(session.locataire(), page), queryFn: () => gateway.listerExports(page) });
}

/** Exporter consigne la demande : le registre est relu. */
export function useExporterTenant(): UseMutationResult<FichierTelecharge, Error, string> {
  const gateway = usePortabiliteGateway();
  const client = useQueryClient();
  const session = useSession();
  return useMutation({ mutationFn: (motif: string) => gateway.exporter(motif),
    onSuccess: () => client.invalidateQueries({ queryKey: clesPortabilite.tout(session.locataire()) }) });
}
