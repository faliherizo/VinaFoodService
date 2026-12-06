import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { PageListe } from "../../domaine/modele/Cycle";
import type { ComparaisonScenarios, DemandeSimulation, NouveauScenario, ScenarioResume, Simulation } from "../../domaine/modele/Simulation";
import { estComparable } from "../../domaine/regle/simulation";
import { clesMenu } from "../cle/clesMenu";
import { useMenuGateway } from "./useMenuGateway";

/** Simule un scénario sans rien écrire (POST, mais sans effet : rien n'est mis en cache). */
export function useSimuler(): UseMutationResult<Simulation, Error, DemandeSimulation> {
  const gateway = useMenuGateway();
  return useMutation({ mutationFn: (demande: DemandeSimulation) => gateway.simuler(demande) });
}

/** Scénarios enregistrés du cycle, du plus récent au plus ancien ; rien n'est demandé sans cycle. */
export function useScenarios(cycle: string, page: number): UseQueryResult<PageListe<ScenarioResume>> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.scenarios(session.locataire(), cycle, page), queryFn: () => gateway.listerScenarios(cycle, page),
    enabled: cycle !== "" });
}

/** Un scénario enregistré, recalculé à la lecture ; rien n'est demandé sans scénario choisi. */
export function useScenario(cycle: string, scenario: string): UseQueryResult<Simulation> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.scenario(session.locataire(), cycle, scenario), queryFn: () => gateway.lireScenario(cycle, scenario),
    enabled: cycle !== "" && scenario !== "", retry: false });
}

/** Deux ou trois scénarios recalculés côte à côte ; rien n'est demandé hors de ces bornes. */
export function useComparaison(cycle: string, scenarios: readonly string[]): UseQueryResult<ComparaisonScenarios> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.comparaison(session.locataire(), cycle, scenarios),
    queryFn: () => gateway.comparerScenarios(cycle, scenarios), enabled: cycle !== "" && estComparable(scenarios), retry: false });
}

/** Enregistre un scénario, puis relit la liste des scénarios du cycle. */
export function useEnregistrerScenario(): UseMutationResult<string, Error, NouveauScenario> {
  const gateway = useMenuGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: (nouveau: NouveauScenario) => gateway.enregistrerScenario(nouveau),
    onSuccess: (_id, nouveau) => client.invalidateQueries({ queryKey: [...clesMenu.cycle(session.locataire(), nouveau.demande.cycleId),
      "simulations"] }) });
}

/** Applique les remplacements d'un scénario sur la version lue, puis relit le cycle, ses recommandations et ses simulations. */
export function useAppliquerScenario(): UseMutationResult<number, Error, { readonly cycle: string; readonly scenario: string;
  readonly version: number; }> {
  const gateway = useMenuGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ cycle, scenario, version }) => gateway.appliquerScenario(cycle, scenario, version),
    onSuccess: () => client.invalidateQueries({ queryKey: clesMenu.cycles(session.locataire()) }) });
}
