import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { PageDe, ValeurCatalogue } from "../../domaine/modele/Catalogue";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

/** Une page des valeurs d'un catalogue, historique compris (valeurs retirées). */
export function useValeursCatalogue(catalogue: string, page: number): UseQueryResult<PageDe<ValeurCatalogue>> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  return useQuery({
    queryKey: [...clesReferentiel.valeurs(session.locataire(), catalogue), "page", page],
    queryFn: () => gateway.listerValeurs(catalogue, page),
  });
}
