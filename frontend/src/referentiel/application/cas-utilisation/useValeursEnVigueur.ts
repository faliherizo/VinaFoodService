import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { ValeurCatalogue } from "../../domaine/modele/Catalogue";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

/** Valeurs en vigueur aujourd'hui : cibles proposées pour une nouvelle correspondance. */
export function useValeursEnVigueur(catalogue: string): UseQueryResult<readonly ValeurCatalogue[]> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  return useQuery({
    queryKey: [...clesReferentiel.valeurs(session.locataire(), catalogue), "en-vigueur"],
    queryFn: () => gateway.listerValeursEnVigueur(catalogue),
  });
}
