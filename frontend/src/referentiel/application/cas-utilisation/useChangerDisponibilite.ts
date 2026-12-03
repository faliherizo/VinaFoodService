import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { ChangementDisponibilite } from "../../domaine/modele/Catalogue";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

/** Suspend ou réactive une valeur (MT-04 bis) puis invalide les valeurs du catalogue, listes de choix comprises. */
export function useChangerDisponibilite(catalogue: string, valeur: string): UseMutationResult<void, Error, ChangementDisponibilite> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (changement: ChangementDisponibilite) => gateway.changerDisponibilite(catalogue, valeur, changement),
    onSuccess: () => client.invalidateQueries({ queryKey: clesReferentiel.valeurs(session.locataire(), catalogue) }),
  });
}
