import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/** Désigne le catalogue des types d'installation, puis invalide toute la structure du tenant (types et libellés affichés). */
export function useDesignerCatalogueTypes(): UseMutationResult<void, Error, string> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (catalogue: string) => gateway.designerCatalogueTypes(catalogue),
    onSuccess: () => client.invalidateQueries({ queryKey: clesOrganisation.tout(session.locataire()) }),
  });
}
