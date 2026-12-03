import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { BlocAide, ComplementAide } from "../../domaine/modele/Aide";
import { clesConfiguration } from "../cle/clesConfiguration";
import { useConfigurationGateway } from "./useConfigurationGateway";

/** Complément d'aide de l'organisation pour un écran ; jamais demandé par la console de la plateforme (aucun tenant, H-4). */
export function useComplementAide(cle: string): UseQueryResult<ComplementAide | null> {
  const gateway = useConfigurationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesConfiguration.aide(session.locataire(), cle), queryFn: () => gateway.lireComplementAide(cle),
    enabled: session.portee() === "locataire" });
}

export function useComplementsAide(): UseQueryResult<readonly ComplementAide[]> {
  const gateway = useConfigurationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesConfiguration.aides(session.locataire()), queryFn: () => gateway.listerComplementsAide() });
}

/** Complément saisi pour un écran. */
export interface SaisieComplement {
  readonly cle: string;
  readonly blocs: Readonly<Record<string, readonly BlocAide[]>>;
}

/** Toute écriture invalide les lectures de configuration du tenant (aides comprises). */
function useInvalidation(): () => Promise<void> {
  const client = useQueryClient();
  const session = useSession();
  return () => client.invalidateQueries({ queryKey: clesConfiguration.tout(session.locataire()) });
}

export function useDefinirComplementAide(): UseMutationResult<void, Error, SaisieComplement> {
  const gateway = useConfigurationGateway();
  return useMutation({ mutationFn: (saisie: SaisieComplement) => gateway.definirComplementAide(saisie.cle, saisie.blocs),
    onSuccess: useInvalidation() });
}

export function useRetirerComplementAide(): UseMutationResult<void, Error, string> {
  const gateway = useConfigurationGateway();
  return useMutation({ mutationFn: (cle: string) => gateway.retirerComplementAide(cle), onSuccess: useInvalidation() });
}
