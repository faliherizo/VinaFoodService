import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { NouvelleCorrespondance } from "../../domaine/modele/Catalogue";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

/** Crée une correspondance puis invalide les correspondances du catalogue. */
export function useCreerCorrespondance(catalogue: string): UseMutationResult<string, Error, NouvelleCorrespondance> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (nouvelle: NouvelleCorrespondance) => gateway.creerCorrespondance(catalogue, nouvelle),
    onSuccess: () => client.invalidateQueries({ queryKey: clesReferentiel.correspondances(session.locataire(), catalogue) }),
  });
}
