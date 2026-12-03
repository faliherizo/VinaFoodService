import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { LibellesSaisis } from "../../domaine/modele/Catalogue";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

/** Libellés saisis sur la version lue du catalogue (EF-03). */
export interface ModificationCatalogue {
  readonly libelles: LibellesSaisis;
  readonly version: number;
}

/** Modifie les libellés d'un catalogue (MT-04 bis) sur la version lue, puis invalide la liste du tenant. */
export function useModifierCatalogue(catalogue: string): UseMutationResult<void, Error, ModificationCatalogue> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ libelles, version }: ModificationCatalogue) => gateway.modifierCatalogue(catalogue, libelles, version),
    onSuccess: () => client.invalidateQueries({ queryKey: clesReferentiel.catalogues(session.locataire()) }),
  });
}
