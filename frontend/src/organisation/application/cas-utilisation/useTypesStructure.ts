import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { TypeStructure } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/** Types de site du catalogue désigné (référentiel borné, ≤ 200), retirés compris. */
export function useTypesSite(): UseQueryResult<readonly TypeStructure[]> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesOrganisation.types(session.locataire()), queryFn: () => gateway.listerTypes() });
}

/** Types de lieu de stockage du catalogue désigné, retirés compris. */
export function useTypesLieux(): UseQueryResult<readonly TypeStructure[]> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesOrganisation.typesLieux(session.locataire()), queryFn: () => gateway.listerTypesLieux() });
}
