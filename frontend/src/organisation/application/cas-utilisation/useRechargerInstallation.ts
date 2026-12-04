import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Installation } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/**
 * Relit la version courante d'un site à la demande, après une modification concurrente (ADR 0040) : jamais servie du cache,
 * puisque l'objet de la relecture est précisément ce qui a changé.
 */
export function useRechargerInstallation(installation: string): UseMutationResult<Installation, Error, void> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: () => client.query({ queryKey: clesOrganisation.installation(session.locataire(), installation),
      queryFn: () => gateway.lireInstallation(installation), staleTime: 0 }),
  });
}
