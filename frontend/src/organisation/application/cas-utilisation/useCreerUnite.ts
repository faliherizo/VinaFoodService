import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { NouvelleStructure } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/** Ajoute une unité à une installation puis invalide ses unités. */
export function useCreerUnite(installation: string): UseMutationResult<string, Error, NouvelleStructure> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (nouvelle: NouvelleStructure) => gateway.creerUnite(installation, nouvelle),
    onSuccess: () => client.invalidateQueries({ queryKey: clesOrganisation.unites(session.locataire(), installation) }),
  });
}
