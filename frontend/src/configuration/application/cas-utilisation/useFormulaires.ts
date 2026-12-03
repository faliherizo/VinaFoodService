import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { CatalogueTenant, ChampSaisi, Formulaire, NouveauFormulaire } from "../../domaine/modele/Formulaire";
import { clesConfiguration } from "../cle/clesConfiguration";
import { useConfigurationGateway } from "./useConfigurationGateway";

export function useFormulaires(): UseQueryResult<readonly Formulaire[]> {
  const gateway = useConfigurationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesConfiguration.formulaires(session.locataire()), queryFn: () => gateway.listerFormulaires() });
}

export function useCataloguesTenant(): UseQueryResult<readonly CatalogueTenant[]> {
  const gateway = useConfigurationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesConfiguration.catalogues(session.locataire()), queryFn: () => gateway.listerCatalogues() });
}

function useInvalidation(): () => Promise<void> {
  const client = useQueryClient();
  const session = useSession();
  return () => client.invalidateQueries({ queryKey: clesConfiguration.formulaires(session.locataire()) });
}

export function useCreerFormulaire(): UseMutationResult<string, Error, NouveauFormulaire> {
  const gateway = useConfigurationGateway();
  return useMutation({ mutationFn: (nouveau: NouveauFormulaire) => gateway.creerFormulaire(nouveau), onSuccess: useInvalidation() });
}

export function useRedigerFormulaire(formulaire: string): UseMutationResult<void, Error, readonly ChampSaisi[]> {
  const gateway = useConfigurationGateway();
  return useMutation({ mutationFn: (champs: readonly ChampSaisi[]) => gateway.redigerFormulaire(formulaire, champs), onSuccess: useInvalidation() });
}

export function usePublierFormulaire(): UseMutationResult<void, Error, string> {
  const gateway = useConfigurationGateway();
  return useMutation({ mutationFn: (formulaire: string) => gateway.publierFormulaire(formulaire), onSuccess: useInvalidation() });
}
