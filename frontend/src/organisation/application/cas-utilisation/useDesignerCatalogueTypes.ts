import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { DesignationCatalogues } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/** Désigne les catalogues des types de site et de lieu, puis invalide toute la structure du tenant (types et libellés affichés). */
export function useDesignerCatalogueTypes(): UseMutationResult<void, Error, DesignationCatalogues> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (designation: DesignationCatalogues) => gateway.designerCatalogues(designation),
    onSuccess: () => client.invalidateQueries({ queryKey: clesOrganisation.tout(session.locataire()) }),
  });
}
