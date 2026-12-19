import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { createContext, useContext } from "react";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { ParametresSynchronisation } from "../../domaine/modele/ParametresSynchronisation";
import type { ParametresSynchronisationGateway } from "../port/ParametresSynchronisationGateway";

export const ContexteParametresSynchronisation = createContext<ParametresSynchronisationGateway | null>(null);

function useGateway(): ParametresSynchronisationGateway {
  const gateway = useContext(ContexteParametresSynchronisation);
  if (gateway === null) throw new Error("ContexteParametresSynchronisation absent : composer l'application avec ses fournisseurs.");
  return gateway;
}

function cle(locataire: string | null): readonly unknown[] {
  return ["synchronisation", locataire, "parametres"];
}

/** Paramètres de la synchronisation du tenant ; clé préfixée du tenant. */
export function useParametresSynchronisation(): UseQueryResult<ParametresSynchronisation> {
  const gateway = useGateway();
  const session = useSession();
  return useQuery({ queryKey: cle(session.locataire()), queryFn: () => gateway.lireParametres() });
}

export function useRemplacerParametresSynchronisation():
UseMutationResult<void, Error, { readonly duree: string; readonly version: number }> {
  const gateway = useGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ duree, version }) => gateway.remplacerParametres(duree, version),
    onSuccess: () => client.invalidateQueries({ queryKey: cle(session.locataire()) }) });
}

/** Relit la version courante (après un conflit), sans effacer la saisie. */
export function useRechargerParametresSynchronisation(): UseMutationResult<ParametresSynchronisation, Error, void> {
  const gateway = useGateway();
  return useMutation({ mutationFn: () => gateway.lireParametres() });
}
