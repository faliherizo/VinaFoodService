import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Calage, JourneeThematique, Site } from "../../domaine/modele/Cycle";
import { clesMenu } from "../cle/clesMenu";
import { useMenuGateway } from "./useMenuGateway";

/** Sites du tenant (le serveur ne rend que ceux de la portée de l'utilisatrice). */
export function useSites(): UseQueryResult<readonly Site[]> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.sites(session.locataire()), queryFn: () => gateway.listerSites() });
}

/** Journées thématiques du catalogue désigné ; aucune si le tenant n'en a pas désigné. */
export function useJourneesThematiques(): UseQueryResult<readonly JourneeThematique[]> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.journees(session.locataire()), queryFn: () => gateway.listerJourneesThematiques() });
}

/** Durée proposée pour un site et un premier jour ; rien n'est demandé tant que l'un des deux manque. */
export function useCalage(siteId: string, debut: string): UseQueryResult<Calage> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.calage(session.locataire(), siteId, debut), queryFn: () => gateway.lireCalage(siteId, debut),
    enabled: siteId !== "" && debut !== "" });
}
