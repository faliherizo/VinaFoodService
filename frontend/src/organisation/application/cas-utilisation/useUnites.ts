import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Unite } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/** Unités d'une installation du tenant. */
export function useUnites(installation: string): UseQueryResult<readonly Unite[]> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  return useQuery({
    queryKey: clesOrganisation.unites(session.locataire(), installation),
    queryFn: () => gateway.listerUnites(installation),
  });
}
