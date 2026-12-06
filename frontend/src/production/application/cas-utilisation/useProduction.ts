import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  CorrectionPerte, Denree, JourneeProduction, Mets, NouveauSurplus, NouvellePerte, PageListe, ParametresProduction, Perte,
  ReemploiSurplus, ReferencesProduction, ReglageProduction, SaisieProductionRepas, Site, Surplus,
} from "../../domaine/modele/Production";
import type { DemandeRecommandation, RecommandationRepas } from "../../domaine/modele/Recommandation";
import { clesProduction } from "../cle/clesProduction";
import { useProductionGateway } from "./useProductionGateway";

/** Texte minimal d'une recherche de denrée (le serveur refuse en deçà). */
const RECHERCHE_MINIMALE = 2;

/** Sites du tenant (le serveur ne rend que ceux de la portée de l'utilisateur). */
export function useSitesProduction(): UseQueryResult<readonly Site[]> {
  const gateway = useProductionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesProduction.sites(session.locataire()), queryFn: () => gateway.listerSites() });
}

/** Référentiels du tenant et lieux du site ; rien n'est demandé tant qu'aucun site n'est choisi. */
export function useReferencesProduction(siteId: string): UseQueryResult<ReferencesProduction> {
  const gateway = useProductionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesProduction.references(session.locataire(), siteId), queryFn: () => gateway.references(siteId),
    enabled: siteId !== "" });
}

/** Mets du bottin, par page. */
export function useMetsProduction(page: number): UseQueryResult<PageListe<Mets>> {
  const gateway = useProductionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesProduction.mets(session.locataire(), page), queryFn: () => gateway.mets(page) });
}

/** Denrées actives dont le nom contient le texte ; aucune demande sous deux caractères. */
export function useDenreesProduction(texte: string): UseQueryResult<readonly Denree[]> {
  const gateway = useProductionGateway();
  const session = useSession();
  const recherche = texte.trim();
  return useQuery({ queryKey: clesProduction.denrees(session.locataire(), recherche), queryFn: () => gateway.denrees(recherche),
    enabled: recherche.length >= RECHERCHE_MINIMALE });
}

/** Production du site pour un jour. */
export function useJournee(siteId: string, jour: string): UseQueryResult<JourneeProduction> {
  const gateway = useProductionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesProduction.journee(session.locataire(), siteId, jour), queryFn: () => gateway.journee(siteId, jour),
    enabled: siteId !== "" });
}

/** Surplus du site encore utilisables ce jour-là, par page. */
export function useSurplus(siteId: string, jour: string, page: number): UseQueryResult<PageListe<Surplus>> {
  const gateway = useProductionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesProduction.surplusDuJour(session.locataire(), siteId, jour, page),
    queryFn: () => gateway.surplus(siteId, jour, page), enabled: siteId !== "" });
}

/** Réemplois proposés par le menu pour les surplus du site ce jour-là ; rien n'est demandé sans `menu.lire`. */
export function useReemplois(siteId: string, jour: string, estPermis: boolean): UseQueryResult<readonly ReemploiSurplus[]> {
  const gateway = useProductionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesProduction.reemplois(session.locataire(), siteId, jour), queryFn: () => gateway.reemplois(siteId, jour),
    enabled: estPermis && siteId !== "", retry: false });
}

/** Pertes en vigueur du site ce jour-là, par page. */
export function usePertes(siteId: string, jour: string, page: number): UseQueryResult<PageListe<Perte>> {
  const gateway = useProductionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesProduction.pertesDuJour(session.locataire(), siteId, jour, page),
    queryFn: () => gateway.pertes(siteId, jour, page), enabled: siteId !== "" });
}

/** Paramètres de production du tenant et leur version. */
export function useParametresProduction(): UseQueryResult<ParametresProduction> {
  const gateway = useProductionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesProduction.parametres(session.locataire()), queryFn: () => gateway.lireParametres() });
}

function useInvalider(): (...cles: readonly (readonly unknown[])[]) => Promise<void> {
  const client = useQueryClient();
  return async (...cles) => {
    await Promise.all(cles.map((cle) => client.invalidateQueries({ queryKey: cle })));
  };
}

/** Enregistre la production d'un repas, puis invalide les journées du tenant. */
export function useEnregistrerProduction(): UseMutationResult<void, Error, SaisieProductionRepas> {
  const gateway = useProductionGateway();
  const session = useSession();
  const invalider = useInvalider();
  return useMutation({ mutationFn: (saisie: SaisieProductionRepas) => gateway.enregistrerProduction(saisie),
    onSuccess: () => invalider(clesProduction.journees(session.locataire())) });
}

/** Enregistre un surplus, puis invalide les surplus du tenant. */
export function useEnregistrerSurplus(): UseMutationResult<string, Error, NouveauSurplus> {
  const gateway = useProductionGateway();
  const session = useSession();
  const invalider = useInvalider();
  return useMutation({ mutationFn: (nouveau: NouveauSurplus) => gateway.enregistrerSurplus(nouveau),
    onSuccess: () => invalider(clesProduction.surplus(session.locataire())) });
}

/** Enregistre une perte, puis invalide les pertes du tenant. */
export function useEnregistrerPerte(): UseMutationResult<string, Error, NouvellePerte> {
  const gateway = useProductionGateway();
  const session = useSession();
  const invalider = useInvalider();
  return useMutation({ mutationFn: (nouvelle: NouvellePerte) => gateway.enregistrerPerte(nouvelle),
    onSuccess: () => invalider(clesProduction.pertes(session.locataire())) });
}

/** Corrige une perte par une écriture motivée, puis invalide les pertes du tenant. */
export function useCorrigerPerte(): UseMutationResult<string, Error, CorrectionPerte> {
  const gateway = useProductionGateway();
  const session = useSession();
  const invalider = useInvalider();
  return useMutation({ mutationFn: (correction: CorrectionPerte) => gateway.corrigerPerte(correction),
    onSuccess: () => invalider(clesProduction.pertes(session.locataire())) });
}

/** Remplace les paramètres sur la version lue, puis invalide les paramètres et les journées du tenant. */
export function useRemplacerParametresProduction():
UseMutationResult<void, Error, { readonly reglage: ReglageProduction; readonly version: number }> {
  const gateway = useProductionGateway();
  const session = useSession();
  const invalider = useInvalider();
  return useMutation({ mutationFn: ({ reglage, version }) => gateway.remplacerParametres(reglage, version),
    onSuccess: () => invalider(clesProduction.parametres(session.locataire()), clesProduction.journees(session.locataire())) });
}

/** Relit la version courante des paramètres (après un conflit), sans effacer la saisie. */
export function useRechargerParametresProduction(): UseMutationResult<ParametresProduction, Error, void> {
  const gateway = useProductionGateway();
  return useMutation({ mutationFn: () => gateway.lireParametres() });
}

/**
 * Quantités recommandées des mets d'un repas (VF-18), lues seulement avec la permission de lire les prévisions ; une
 * recommandation est un conseil, son échec n'empêche jamais de saisir la production.
 */
export function useRecommandation(demande: DemandeRecommandation, permise: boolean): UseQueryResult<RecommandationRepas> {
  const gateway = useProductionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesProduction.recommandation(session.locataire(), demande), queryFn: () => gateway.recommandation(demande),
    enabled: permise });
}
