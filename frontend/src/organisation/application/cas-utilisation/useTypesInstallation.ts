import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { TypeInstallation } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/** Types d'installation du catalogue du tenant (référentiel borné, ≤ 200), retirés compris. */
export function useTypesInstallation(): UseQueryResult<readonly TypeInstallation[]> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesOrganisation.types(session.locataire()), queryFn: () => gateway.listerTypes() });
}
