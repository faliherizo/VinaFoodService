import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Installation } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/** Installations du tenant (référentiel borné, ≤ 200). */
export function useInstallations(): UseQueryResult<readonly Installation[]> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesOrganisation.installations(session.locataire()), queryFn: () => gateway.listerInstallations() });
}
