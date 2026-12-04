import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { ParametresOrganisation } from "../../domaine/modele/Installation";
import { clesOrganisation } from "../cle/clesOrganisation";
import { useOrganisationGateway } from "./useOrganisationGateway";

/** Catalogues des types de site et de lieu désignés par le tenant et catalogues proposés au choix. */
export function useParametresOrganisation(): UseQueryResult<ParametresOrganisation> {
  const gateway = useOrganisationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesOrganisation.parametres(session.locataire()), queryFn: () => gateway.lireParametres() });
}
