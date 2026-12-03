import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { NouvelleValeur } from "../../domaine/modele/Catalogue";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

/** Ajoute une valeur au catalogue puis invalide ses valeurs (toutes les pages). */
export function useCreerValeur(catalogue: string): UseMutationResult<string, Error, NouvelleValeur> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (nouvelle: NouvelleValeur) => gateway.creerValeur(catalogue, nouvelle),
    onSuccess: () => client.invalidateQueries({ queryKey: clesReferentiel.valeurs(session.locataire(), catalogue) }),
  });
}
