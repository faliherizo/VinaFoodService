import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { NouvelleInstallation } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/** Crée une installation puis invalide la liste du tenant. */
export function useCreerInstallation(): UseMutationResult<string, Error, NouvelleInstallation> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (nouvelle: NouvelleInstallation) => gateway.creerInstallation(nouvelle),
    onSuccess: () => client.invalidateQueries({ queryKey: clesOrganisation.installations(session.locataire()) }),
  });
}
