import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { NouveauPartenaire, Partenaire } from "../../domaine/modele/Partenaire";
import { clesOrganisation } from "../cle/clesOrganisation";
import { usePartenaireGateway } from "./usePartenaireGateway";

/** Partenaires du tenant, triés par code. */
export function usePartenaires(): UseQueryResult<readonly Partenaire[]> {
  const gateway = usePartenaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesOrganisation.partenaires(session.locataire()), queryFn: () => gateway.listerPartenaires() });
}

/** Inscrit un partenaire puis invalide la liste du tenant. */
export function useInscrirePartenaire(): UseMutationResult<string, Error, NouveauPartenaire> {
  const gateway = usePartenaireGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (nouveau: NouveauPartenaire) => gateway.inscrirePartenaire(nouveau),
    onSuccess: () => client.invalidateQueries({ queryKey: clesOrganisation.partenaires(session.locataire()) }),
  });
}
