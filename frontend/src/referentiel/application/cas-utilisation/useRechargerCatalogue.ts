import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Catalogue } from "../../domaine/modele/Catalogue";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

/**
 * Relit la version courante d'un catalogue à la demande, après une édition concurrente (EF-03) : jamais servie du cache, puisque
 * l'objet de la relecture est précisément ce qui a changé.
 */
export function useRechargerCatalogue(catalogue: string): UseMutationResult<Catalogue, Error, void> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: () => client.query({ queryKey: clesReferentiel.catalogue(session.locataire(), catalogue),
      queryFn: () => gateway.lireCatalogue(catalogue), staleTime: 0 }),
  });
}
