import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { LieuStockage } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/** Lieux de stockage d'un site du tenant. */
export function useLieuxStockage(installation: string): UseQueryResult<readonly LieuStockage[]> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  return useQuery({
    queryKey: clesOrganisation.lieux(session.locataire(), installation),
    queryFn: () => gateway.listerLieuxStockage(installation),
  });
}
