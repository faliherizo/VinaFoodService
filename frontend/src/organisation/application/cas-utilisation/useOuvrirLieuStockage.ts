import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { NouveauLieuStockage } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/** Ouvre un lieu de stockage dans un site puis invalide ses lieux. */
export function useOuvrirLieuStockage(installation: string): UseMutationResult<string, Error, NouveauLieuStockage> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (nouveau: NouveauLieuStockage) => gateway.ouvrirLieuStockage(installation, nouveau),
    onSuccess: () => client.invalidateQueries({ queryKey: clesOrganisation.lieux(session.locataire(), installation) }),
  });
}
