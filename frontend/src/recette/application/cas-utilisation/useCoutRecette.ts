import { createContext, useContext } from "react";
import { keepPreviousData, useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { CoutRecette, CoutVersion, DemandeCoutVersion, SiteCout } from "../../domaine/modele/Cout";
import { clesRecette } from "../cle/clesRecette";
import type { CoutRecetteGateway } from "../port/CoutRecetteGateway";

export const ContexteCoutRecette = createContext<CoutRecetteGateway | null>(null);

export function useCoutRecetteGateway(): CoutRecetteGateway {
  const gateway = useContext(ContexteCoutRecette);
  if (gateway === null) throw new Error("ContexteCoutRecette absent : composer l'application avec ses fournisseurs.");
  return gateway;
}

export function useSitesCoutRecette(): UseQueryResult<readonly SiteCout[]> {
  const gateway = useCoutRecetteGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRecette.sitesCout(session.locataire()), queryFn: () => gateway.listerSites() });
}

/** Coûts des recettes d'une page du bottin, en une lecture ; rien n'est demandé sans site ni recette. */
export function useCoutsBottin(siteId: string, recetteIds: readonly string[]): UseQueryResult<readonly CoutRecette[]> {
  const gateway = useCoutRecetteGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRecette.coutsBottin(session.locataire(), siteId, recetteIds),
    queryFn: () => gateway.lireCoutsBottin(siteId, recetteIds), enabled: siteId !== "" && recetteIds.length > 0 });
}

/** Le coût précédent reste affiché pendant qu'une autre variante ou un autre lot se calcule ; rien n'est demandé sans site. */
export function useCoutVersion(id: string, numero: number, demande: DemandeCoutVersion): UseQueryResult<CoutVersion> {
  const gateway = useCoutRecetteGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRecette.coutVersion(session.locataire(), id, numero, demande),
    queryFn: () => gateway.lireCoutVersion(id, numero, demande), enabled: demande.siteId !== "", placeholderData: keepPreviousData });
}
