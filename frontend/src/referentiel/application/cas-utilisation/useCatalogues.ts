import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Catalogue } from "../../domaine/modele/Catalogue";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

/** Catalogues du tenant (référentiel borné, ≤ 200). */
export function useCatalogues(): UseQueryResult<readonly Catalogue[]> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesReferentiel.catalogues(session.locataire()), queryFn: () => gateway.listerCatalogues() });
}
