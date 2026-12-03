import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { NouveauCatalogue } from "../../domaine/modele/Catalogue";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

/** Crée un catalogue puis invalide la liste du tenant. */
export function useCreerCatalogue(): UseMutationResult<string, Error, NouveauCatalogue> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (nouveau: NouveauCatalogue) => gateway.creerCatalogue(nouveau),
    onSuccess: () => client.invalidateQueries({ queryKey: clesReferentiel.catalogues(session.locataire()) }),
  });
}
