import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Affectation, NouvelleAffectation } from "../../domaine/modele/Partenaire";
import { clesOrganisation } from "../cle/clesOrganisation";
import { usePartenaireGateway } from "./usePartenaireGateway";

/** Affectations d'un partenaire, les plus récentes d'abord. */
export function useAffectations(partenaire: string): UseQueryResult<readonly Affectation[]> {
  const gateway = usePartenaireGateway();
  const session = useSession();
  return useQuery({
    queryKey: clesOrganisation.affectations(session.locataire(), partenaire),
    queryFn: () => gateway.listerAffectations(partenaire),
  });
}

function useInvalider(partenaire: string): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesOrganisation.affectations(session.locataire(), partenaire) });
}

/** Affecte le prestataire à un site puis relit ses affectations. */
export function useAffecter(partenaire: string): UseMutationResult<string, Error, NouvelleAffectation> {
  const gateway = usePartenaireGateway();
  const invalider = useInvalider(partenaire);
  return useMutation({ mutationFn: (nouvelle: NouvelleAffectation) => gateway.affecter(partenaire, nouvelle), onSuccess: invalider });
}

export interface FinAffectation {
  readonly affectation: string;
  readonly date: string;
}

/** Termine une affectation à la date saisie (exclue) puis relit les affectations du partenaire. */
export function useTerminerAffectation(partenaire: string): UseMutationResult<void, Error, FinAffectation> {
  const gateway = usePartenaireGateway();
  const invalider = useInvalider(partenaire);
  return useMutation({
    mutationFn: ({ affectation, date }: FinAffectation) => gateway.terminerAffectation(partenaire, affectation, date),
    onSuccess: invalider,
  });
}
