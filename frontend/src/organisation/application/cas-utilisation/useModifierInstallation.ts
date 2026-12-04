import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { ModificationInstallation } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

interface Modification {
  readonly installation: string;
  readonly version: number;
  readonly reglage: ModificationInstallation;
}

/** Modifie un site sur la version lue (VF-01d, ADR 0040) puis invalide la liste du tenant, qui porte la nouvelle version. */
export function useModifierInstallation(): UseMutationResult<void, Error, Modification> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (modification: Modification) =>
      gateway.modifierInstallation(modification.installation, modification.reglage, modification.version),
    onSuccess: () => client.invalidateQueries({ queryKey: clesOrganisation.installations(session.locataire()) }),
  });
}
