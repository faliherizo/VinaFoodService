import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  Controles, CoutPrevisionnel, GabaritMets, MetsClasse, ModificationMenu, ParametresCout, PopularitesCycle, ReferencesMenu, SaisieRepas,
} from "../../domaine/modele/Composition";
import type { PageListe } from "../../domaine/modele/Cycle";
import { clesMenu } from "../cle/clesMenu";
import type { RetourCycle } from "../port/MenuGateway";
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

/** Gabarits parmi les mets d'un repas (1 à 8, triés pour la clé) ; rien n'est demandé sans mets. */
export function useVariantesMets(recettes: readonly string[]): UseQueryResult<readonly GabaritMets[]> {
  const gateway = useMenuGateway();
  const session = useSession();
  const triees = [...new Set(recettes)].sort();
  return useQuery({ queryKey: clesMenu.variantesMets(session.locataire(), triees), queryFn: () => gateway.lireVariantesMets(triees),
    enabled: triees.length > 0 });
}

/** Stratégie du coût par convive du tenant et stratégies offertes. */
export function useParametresCout(): UseQueryResult<ParametresCout> {
  const gateway = useMenuGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMenu.parametresCout(session.locataire()), queryFn: () => gateway.lireParametresCout() });
}

/** Remplace la stratégie du coût par convive sur la version lue ; relit les paramètres et les coûts des cycles. */
export function useRemplacerParametresCout(): UseMutationResult<void, Error, { readonly strategie: string; readonly version: number }> {
  const gateway = useMenuGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ strategie, version }) => gateway.remplacerParametresCout(strategie, version),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: clesMenu.parametresCout(session.locataire()) });
      await client.invalidateQueries({ queryKey: clesMenu.cycles(session.locataire()) });
    } });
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

/** Transition de validation sur la version lue : soumettre, approuver, ou retourner avec des commentaires (général, par cellule). */
export type Transition =
  | { readonly nature: "soumission"; readonly version: number }
  | { readonly nature: "approbation"; readonly version: number }
  | { readonly nature: "retour"; readonly version: number; readonly retour: RetourCycle };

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
        return gateway.retournerCycle(cycle, transition.retour, transition.version);
    }
  };
  return useMutation({ mutationFn: executer, onSuccess: invalider });
}

/** Crée la nouvelle version d'un cycle approuvé (VF-90) ; rend son identifiant et relit les cycles du tenant. */
export function useCreerNouvelleVersion(cycle: string): UseMutationResult<string, Error, void> {
  const gateway = useMenuGateway();
  const invalider = useInvaliderCycle();
  return useMutation({ mutationFn: () => gateway.creerNouvelleVersion(cycle), onSuccess: invalider });
}
