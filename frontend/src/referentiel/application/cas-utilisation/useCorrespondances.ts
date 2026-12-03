import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Correspondance, PageDe } from "../../domaine/modele/Catalogue";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

/** Une page des correspondances d'un catalogue, historique compris (correspondances remplacées). */
export function useCorrespondances(catalogue: string, page: number): UseQueryResult<PageDe<Correspondance>> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  return useQuery({
    queryKey: [...clesReferentiel.correspondances(session.locataire(), catalogue), "page", page],
    queryFn: () => gateway.listerCorrespondances(catalogue, page),
  });
}
