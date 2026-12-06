import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Regle, SaisieRegle, Strategie } from "../../domaine/modele/Composition";
import { clesMenu } from "../cle/clesMenu";
import { useMenuGateway } from "./useMenuGateway";

/** Stratégies offertes par le logiciel et leurs paramètres. */
export function useStrategies(): UseQueryResult<readonly Strategie[]> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.strategies(session.locataire()), queryFn: () => gateway.listerStrategies() });
}

/** Règles de composition du tenant (au plus 30). */
export function useRegles(): UseQueryResult<readonly Regle[]> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.regles(session.locataire()), queryFn: () => gateway.listerRegles() });
}

/** Une règle modifie le contrôle de chaque cycle : règles et cycles du tenant sont relus. */
function useInvaliderRegles(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return async () => {
    await client.invalidateQueries({ queryKey: clesMenu.regles(session.locataire()) });
    await client.invalidateQueries({ queryKey: clesMenu.cycles(session.locataire()) });
  };
}

/** Crée une règle (`regle` absente) ou modifie la règle lue, sur sa version ; réussi ou non (conflit), les règles sont relues. */
export function useDefinirRegle(): UseMutationResult<void, Error, { readonly saisie: SaisieRegle; readonly regle?: Regle | undefined }> {
  const gateway = useMenuGateway();
  const invalider = useInvaliderRegles();
  return useMutation({
    mutationFn: async ({ saisie, regle }) => {
      if (regle === undefined) await gateway.creerRegle(saisie);
      else await gateway.modifierRegle(regle.id, saisie, regle.version);
    },
    onSettled: invalider,
  });
}

/** Remplace les familles d'un mets sur la version lue de son classement ; réussi ou non (conflit), la liste est relue. */
export function useClasserMets(): UseMutationResult<void, Error, { readonly recetteId: string; readonly familles: readonly string[];
  readonly version: number }> {
  const gateway = useMenuGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ recetteId, familles, version }) => gateway.classerMets(recetteId, familles, version),
    onSettled: async () => {
      await client.invalidateQueries({ queryKey: clesMenu.mets(session.locataire()) });
      await client.invalidateQueries({ queryKey: clesMenu.cycles(session.locataire()) });
    },
  });
}
