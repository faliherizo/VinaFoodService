import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

interface Retrait {
  readonly valeur: string;
  readonly date: string;
}

/** Retire une valeur à une date puis invalide les valeurs du catalogue. */
export function useRetirerValeur(catalogue: string): UseMutationResult<void, Error, Retrait> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ valeur, date }: Retrait) => gateway.retirerValeur(catalogue, valeur, date),
    onSuccess: () => client.invalidateQueries({ queryKey: clesReferentiel.valeurs(session.locataire(), catalogue) }),
  });
}
