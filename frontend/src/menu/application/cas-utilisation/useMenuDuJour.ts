import { keepPreviousData, useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { MenuDuJour } from "../../domaine/modele/MenuDuJour";
import { clesMenu } from "../cle/clesMenu";
import { useMenuGateway } from "./useMenuGateway";

/**
 * Menu du jour du site demandé (vide : premier site consultable) au jour demandé (vide : aujourd'hui au fuseau du site). Le menu lu reste
 * affiché pendant la lecture du suivant : les commandes de jour gardent le focus.
 */
export function useMenuDuJour(siteId: string, jour: string): UseQueryResult<MenuDuJour> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.menuDuJour(session.locataire(), siteId, jour), queryFn: () => gateway.lireMenuDuJour(siteId, jour),
    placeholderData: keepPreviousData });
}
