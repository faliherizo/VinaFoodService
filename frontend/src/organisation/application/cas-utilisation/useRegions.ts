import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { NouvelleStructure, Region } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/** Régions du tenant, triées par code (référentiel borné, ≤ 200). */
export function useRegions(): UseQueryResult<readonly Region[]> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesOrganisation.regions(session.locataire()), queryFn: () => gateway.listerRegions() });
}

/** Crée une région puis invalide la liste du tenant. */
export function useCreerRegion(): UseMutationResult<string, Error, NouvelleStructure> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (nouvelle: NouvelleStructure) => gateway.creerRegion(nouvelle),
    onSuccess: () => client.invalidateQueries({ queryKey: clesOrganisation.regions(session.locataire()) }),
  });
}
