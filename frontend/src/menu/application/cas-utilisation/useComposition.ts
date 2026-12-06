import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  Controles, CoutPrevisionnel, MetsClasse, ModificationMenu, PopularitesCycle, ReferencesMenu, SaisieRepas,
} from "../../domaine/modele/Composition";
import type { PageListe } from "../../domaine/modele/Cycle";
import { clesMenu } from "../cle/clesMenu";
import { useMenuGateway } from "./useMenuGateway";

/** Types de repas, familles d'aliments et types de plat du tenant ; listes vides sans désignation. */
export function useReferencesComposition(): UseQueryResult<ReferencesMenu> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.references(session.locataire()), queryFn: () => gateway.lireReferences() });
}

/** Page de mets du bottin ; `typePlatId` vide : tous les types. */
export function useMets(typePlatId: string, page: number): UseQueryResult<PageListe<MetsClasse>> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.pageMets(session.locataire(), typePlatId, page), queryFn: () => gateway.listerMets(typePlatId, page) });
}

/** Contrôle du cycle par les règles actives, au jour de l'horloge du serveur. */
export function useControles(cycle: string): UseQueryResult<Controles> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.controles(session.locataire(), cycle), queryFn: () => gateway.lireControles(cycle) });
}

/** Coût prévisionnel par convive ; rien n'est demandé sans `cout.lire`. */
export function useCoutPrevisionnel(cycle: string, estPermis: boolean): UseQueryResult<CoutPrevisionnel> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.coutPrevisionnel(session.locataire(), cycle), queryFn: () => gateway.lireCoutPrevisionnel(cycle),
    enabled: estPermis });
}

/** Popularité prévue des mets de chaque repas composé, à partir du jour de l'horloge du serveur (EF-24). */
export function usePopularites(cycle: string): UseQueryResult<PopularitesCycle> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.popularites(session.locataire(), cycle), queryFn: () => gateway.lirePopularites(cycle) });
}

/** Remplacements des repas du cycle, du plus récent au plus ancien (EF-27). */
export function useModifications(cycle: string, page: number): UseQueryResult<PageListe<ModificationMenu>> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.modifications(session.locataire(), cycle, page), queryFn: () => gateway.listerModifications(cycle, page) });
}

/** Relit le cycle, ses contrôles, son coût et son historique. */
export function useInvaliderCycle(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesMenu.cycles(session.locataire()) });
}

/** Remplace les choix d'un repas sur la version lue. */
export function useComposerRepas(cycle: string): UseMutationResult<void, Error, { readonly saisie: SaisieRepas; readonly version: number }> {
  const gateway = useMenuGateway();
  const invalider = useInvaliderCycle();
  return useMutation({ mutationFn: ({ saisie, version }) => gateway.composerRepas(cycle, saisie, version), onSuccess: invalider });
}

/** Transition de validation sur la version lue : soumettre, approuver, ou retourner avec un commentaire. */
export type Transition =
  | { readonly nature: "soumission"; readonly version: number }
  | { readonly nature: "approbation"; readonly version: number }
  | { readonly nature: "retour"; readonly version: number; readonly commentaire: string };

export function useTransitionCycle(cycle: string): UseMutationResult<void, Error, Transition> {
  const gateway = useMenuGateway();
  const invalider = useInvaliderCycle();
  const executer = (transition: Transition): Promise<void> => {
    switch (transition.nature) {
      case "soumission":
        return gateway.soumettreCycle(cycle, transition.version);
      case "approbation":
        return gateway.approuverCycle(cycle, transition.version);
      case "retour":
        return gateway.retournerCycle(cycle, transition.commentaire, transition.version);
    }
  };
  return useMutation({ mutationFn: executer, onSuccess: invalider });
}
