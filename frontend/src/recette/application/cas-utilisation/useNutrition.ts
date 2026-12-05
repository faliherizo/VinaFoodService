import { createContext, useContext } from "react";
import { keepPreviousData, useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { NutritionVersion, ParametresNutrition } from "../../domaine/modele/Nutrition";
import type { Substitutions } from "../../domaine/modele/Recette";
import { clesRecette } from "../cle/clesRecette";
import type { NutritionGateway } from "../port/NutritionGateway";

export const ContexteNutrition = createContext<NutritionGateway | null>(null);

export function useNutritionGateway(): NutritionGateway {
  const gateway = useContext(ContexteNutrition);
  if (gateway === null) throw new Error("ContexteNutrition absent : composer l'application avec ses fournisseurs.");
  return gateway;
}

export function useParametresNutrition(): UseQueryResult<ParametresNutrition> {
  const gateway = useNutritionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRecette.parametresNutrition(session.locataire()), queryFn: () => gateway.lireParametres() });
}

/** La valeur précédente reste affichée pendant qu'une autre variante se calcule. */
export function useNutritionVersion(id: string, numero: number, substitutions: Substitutions): UseQueryResult<NutritionVersion> {
  const gateway = useNutritionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRecette.nutrition(session.locataire(), id, numero, substitutions),
    queryFn: () => gateway.lireNutrition(id, numero, substitutions), placeholderData: keepPreviousData });
}

/** Unité choisie et version lue des paramètres. */
export interface DesignationUniteMasse {
  readonly uniteMasseId: string;
  readonly version: number;
}

/** La désignation vaut pour toutes les recettes : les paramètres et toutes les valeurs nutritives du tenant se relisent. */
export function useDesignerUniteMasse(): UseMutationResult<void, Error, DesignationUniteMasse> {
  const gateway = useNutritionGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ uniteMasseId, version }: DesignationUniteMasse) => gateway.designerUniteMasse(uniteMasseId, version),
    onSuccess: () => Promise.all([client.invalidateQueries({ queryKey: clesRecette.parametresNutrition(session.locataire()) }),
      client.invalidateQueries({ queryKey: clesRecette.nutritions(session.locataire()) })]).then(() => undefined) });
}
