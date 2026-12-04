import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Cycle, CycleResume, JourCalendrier, NouveauCycle, PageListe } from "../../domaine/modele/Cycle";
import { clesMenu } from "../cle/clesMenu";
import { useMenuGateway } from "./useMenuGateway";

/** Page de cycles, du plus récent au plus ancien premier jour ; `siteId` vide : tous les sites de la portée. */
export function useCycles(siteId: string, page: number): UseQueryResult<PageListe<CycleResume>> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.pageCycles(session.locataire(), siteId, page), queryFn: () => gateway.listerCycles(siteId, page) });
}

export function useCycle(id: string): UseQueryResult<Cycle> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.cycle(session.locataire(), id), queryFn: () => gateway.lireCycle(id) });
}

/** Calendrier de `du` à `au` inclus. */
export function useCalendrier(id: string, du: string, au: string): UseQueryResult<readonly JourCalendrier[]> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.calendrier(session.locataire(), id, du), queryFn: () => gateway.lireCalendrier(id, du, au) });
}

function useInvaliderCycles(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesMenu.cycles(session.locataire()) });
}

/** Crée un cycle puis invalide les cycles du tenant. */
export function useCreerCycle(): UseMutationResult<string, Error, NouveauCycle> {
  const gateway = useMenuGateway();
  const invalider = useInvaliderCycles();
  return useMutation({ mutationFn: (nouveau: NouveauCycle) => gateway.creerCycle(nouveau), onSuccess: invalider });
}

/** Prévoit (ou remplace) la journée d'exception d'un jour du cycle. */
export function usePrevoirException(cycle: string): UseMutationResult<void, Error, { readonly jour: string; readonly journeeThematiqueId: string }> {
  const gateway = useMenuGateway();
  const invalider = useInvaliderCycles();
  return useMutation({ mutationFn: (exception) => gateway.prevoirException(cycle, exception), onSuccess: invalider });
}

/** Retire la journée d'exception d'un jour du cycle. */
export function useRetirerException(cycle: string): UseMutationResult<void, Error, number> {
  const gateway = useMenuGateway();
  const invalider = useInvaliderCycles();
  return useMutation({ mutationFn: (jour: number) => gateway.retirerException(cycle, jour), onSuccess: invalider });
}
