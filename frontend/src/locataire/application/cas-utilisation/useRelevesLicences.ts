import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { CriteresReleves, PageReleves } from "../../domaine/modele/Licences";
import { clesLicences } from "../cle/clesLicences";
import { useLicencesGateway } from "./useLicencesGateway";

export function useRelevesLicences(criteres: CriteresReleves, page: number): UseQueryResult<PageReleves> {
  const gateway = useLicencesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesLicences.releves(session.locataire(), criteres, page), queryFn: () => gateway.releves(criteres, page) });
}
