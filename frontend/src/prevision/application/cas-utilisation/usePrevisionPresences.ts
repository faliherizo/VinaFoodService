import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  Facteur, NouveauFacteur, ParametresPrevision, PeriodeSite, PrevisionPresences, ReglagePrevision, SaisiePresence, TypesPrevision,
} from "../../domaine/modele/Prevision";
import { clesPrevision } from "../cle/clesPrevision";
import { usePresencesGateway } from "./usePresencesGateway";

/** Prévision expliquée d'un site sur la période ; rien n'est demandé tant qu'aucun site n'est choisi. */
export function usePrevision(periode: PeriodeSite): UseQueryResult<PrevisionPresences> {
  const gateway = usePresencesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPrevision.prevision(session.locataire(), periode.siteId, periode.du, periode.au),
    queryFn: () => gateway.prevoir(periode), enabled: periode.siteId !== "" });
}

/** Types de repas, de travaux et d'événements désignés par le tenant. */
export function useTypesPrevision(): UseQueryResult<TypesPrevision> {
  const gateway = usePresencesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPrevision.types(session.locataire()), queryFn: () => gateway.listerTypes() });
}

/** Facteurs d'un site qui chevauchent la période. */
export function useFacteurs(periode: PeriodeSite): UseQueryResult<readonly Facteur[]> {
  const gateway = usePresencesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPrevision.facteursDuSite(session.locataire(), periode.siteId, periode.du, periode.au),
    queryFn: () => gateway.listerFacteurs(periode) });
}

/** Paramètres de prévision du tenant et leur version. */
export function useParametresPrevision(): UseQueryResult<ParametresPrevision> {
  const gateway = usePresencesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPrevision.parametres(session.locataire()), queryFn: () => gateway.lireParametres() });
}

function useInvalider(): (...cles: readonly (readonly unknown[])[]) => Promise<void> {
  const client = useQueryClient();
  return async (...cles) => {
    await Promise.all(cles.map((cle) => client.invalidateQueries({ queryKey: cle })));
  };
}

/** Enregistre (ou corrige) le réel d'un repas, puis invalide les prévisions du tenant. */
export function useSaisirPresence(): UseMutationResult<void, Error, SaisiePresence> {
  const gateway = usePresencesGateway();
  const session = useSession();
  const invalider = useInvalider();
  return useMutation({ mutationFn: (saisie: SaisiePresence) => gateway.saisirPresence(saisie),
    onSuccess: () => invalider(clesPrevision.previsions(session.locataire())) });
}

/** Déclare un facteur, puis invalide les facteurs et les prévisions du tenant. */
export function useDeclarerFacteur(): UseMutationResult<string, Error, NouveauFacteur> {
  const gateway = usePresencesGateway();
  const session = useSession();
  const invalider = useInvalider();
  return useMutation({ mutationFn: (nouveau: NouveauFacteur) => gateway.declarerFacteur(nouveau),
    onSuccess: () => invalider(clesPrevision.facteurs(session.locataire()), clesPrevision.previsions(session.locataire())) });
}

/** Retire un facteur, puis invalide les facteurs et les prévisions du tenant. */
export function useRetirerFacteur(): UseMutationResult<void, Error, string> {
  const gateway = usePresencesGateway();
  const session = useSession();
  const invalider = useInvalider();
  return useMutation({ mutationFn: (id: string) => gateway.retirerFacteur(id),
    onSuccess: () => invalider(clesPrevision.facteurs(session.locataire()), clesPrevision.previsions(session.locataire())) });
}

/** Remplace les paramètres sur la version lue, puis invalide les paramètres et les prévisions du tenant. */
export function useRemplacerParametres(): UseMutationResult<void, Error, { readonly reglage: ReglagePrevision; readonly version: number }> {
  const gateway = usePresencesGateway();
  const session = useSession();
  const invalider = useInvalider();
  return useMutation({ mutationFn: ({ reglage, version }) => gateway.remplacerParametres(reglage, version),
    onSuccess: () => invalider(clesPrevision.parametres(session.locataire()), clesPrevision.previsions(session.locataire())) });
}

/** Relit la version courante des paramètres (après un conflit), sans effacer la saisie. */
export function useRechargerParametres(): UseMutationResult<ParametresPrevision, Error, void> {
  const gateway = usePresencesGateway();
  return useMutation({ mutationFn: () => gateway.lireParametres() });
}
