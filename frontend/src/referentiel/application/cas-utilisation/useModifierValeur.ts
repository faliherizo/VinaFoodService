import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { ModificationValeur } from "../../domaine/modele/Catalogue";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

/** Modifie les libellés et l'ordre d'une valeur (MT-04, règle 4) puis invalide les valeurs du catalogue. */
export function useModifierValeur(catalogue: string, valeur: string): UseMutationResult<void, Error, ModificationValeur> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (modification: ModificationValeur) => gateway.modifierValeur(catalogue, valeur, modification),
    onSuccess: () => client.invalidateQueries({ queryKey: clesReferentiel.valeurs(session.locataire(), catalogue) }),
  });
}
