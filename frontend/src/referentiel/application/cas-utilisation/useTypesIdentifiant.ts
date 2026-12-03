import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { TypeIdentifiant } from "../../domaine/modele/TypeIdentifiant";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useTypesIdentifiantGateway } from "./useTypesIdentifiantGateway";

/** Types d'identifiant du tenant : la liste n'est jamais connue à la compilation (ADR 0005). */
export function useTypesIdentifiant(): UseQueryResult<readonly TypeIdentifiant[]> {
  const gateway = useTypesIdentifiantGateway();
  const session = useSession();
  return useQuery({ queryKey: clesReferentiel.typesIdentifiant(session.locataire()), queryFn: () => gateway.lister() });
}
