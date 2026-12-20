import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  CoutEstime, DecisionDemande, DemandeAExaminer, DemandeEstimation, Denree, DetailDemande, EtatDemande, ImputationTraiteur, MaDemande,
  Mets, NouvelleDemande, PageListe, ParametresTraiteur, ReferencesTraiteur, SaisieDemande, SaisieImputationTraiteur,
  SaisieParametresTraiteur,
} from "../../domaine/modele/Traiteur";
import { clesTraiteur } from "../cle/clesTraiteur";
import { useTraiteurGateway } from "./useTraiteurGateway";

/** Texte minimal d'une recherche de denrée (le serveur refuse en deçà). */
const RECHERCHE_MINIMALE = 2;

/** Types de traiteur, unités, sites de la portée et délai minimal du tenant. */
export function useReferencesTraiteur(): UseQueryResult<ReferencesTraiteur> {
  const gateway = useTraiteurGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTraiteur.references(session.locataire()), queryFn: () => gateway.references() });
}

/** Demandes du résident, les plus récentes d'abord, par page. */
export function useMesDemandes(page: number): UseQueryResult<PageListe<MaDemande>> {
  const gateway = useTraiteurGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTraiteur.pageMesDemandes(session.locataire(), page), queryFn: () => gateway.mesDemandes(page) });
}

/** Demandes d'un site dans ces états, par page ; rien n'est demandé tant qu'aucun site n'est choisi. */
export function useDemandesSite(siteId: string, etats: readonly EtatDemande[], page: number): UseQueryResult<PageListe<DemandeAExaminer>> {
  const gateway = useTraiteurGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTraiteur.demandesDuSite(session.locataire(), siteId, etats, page),
    queryFn: () => gateway.demandes(siteId, etats, page), enabled: siteId !== "" });
}

/** Détail d'une demande ; rien n'est demandé tant qu'aucune n'est choisie. */
export function useDemande(demandeId: string): UseQueryResult<DetailDemande> {
  const gateway = useTraiteurGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTraiteur.demande(session.locataire(), demandeId), queryFn: () => gateway.demande(demandeId),
    enabled: demandeId !== "" });
}

/** Mets du bottin, par page. */
export function useMetsTraiteur(page: number): UseQueryResult<PageListe<Mets>> {
  const gateway = useTraiteurGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTraiteur.mets(session.locataire(), page), queryFn: () => gateway.mets(page) });
}

/** Denrées actives dont le nom contient le texte ; aucune demande sous deux caractères. */
export function useDenreesTraiteur(texte: string): UseQueryResult<readonly Denree[]> {
  const gateway = useTraiteurGateway();
  const session = useSession();
  const recherche = texte.trim();
  return useQuery({ queryKey: clesTraiteur.denrees(session.locataire(), recherche), queryFn: () => gateway.denrees(recherche),
    enabled: recherche.length >= RECHERCHE_MINIMALE });
}

/** Paramètres du service de traiteur et leur version. */
export function useParametresTraiteur(): UseQueryResult<ParametresTraiteur> {
  const gateway = useTraiteurGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTraiteur.parametres(session.locataire()), queryFn: () => gateway.lireParametres() });
}

/** Invalide les demandes du tenant (celles du résident comme celles des sites) après une écriture. */
function useInvaliderDemandes(): () => Promise<void> {
  const client = useQueryClient();
  const session = useSession();
  return async () => {
    await Promise.all([client.invalidateQueries({ queryKey: clesTraiteur.mesDemandes(session.locataire()) }),
      client.invalidateQueries({ queryKey: clesTraiteur.demandes(session.locataire()) })]);
  };
}

/** Dépose une demande, puis invalide les demandes. */
export function useDeposerDemande(): UseMutationResult<string, Error, NouvelleDemande> {
  const gateway = useTraiteurGateway();
  const invalider = useInvaliderDemandes();
  return useMutation({ mutationFn: (nouvelle: NouvelleDemande) => gateway.deposer(nouvelle), onSuccess: () => invalider() });
}

/** Modifie les détails d'une demande du résident, puis invalide les demandes. */
export function useModifierDemande(): UseMutationResult<void, Error, { readonly demandeId: string; readonly saisie: SaisieDemande }> {
  const gateway = useTraiteurGateway();
  const invalider = useInvaliderDemandes();
  return useMutation({ mutationFn: ({ demandeId, saisie }) => gateway.modifier(demandeId, saisie), onSuccess: () => invalider() });
}

/** Annule une demande du résident, puis invalide les demandes. */
export function useAnnulerDemande(): UseMutationResult<void, Error, string> {
  const gateway = useTraiteurGateway();
  const invalider = useInvaliderDemandes();
  return useMutation({ mutationFn: (demandeId: string) => gateway.annuler(demandeId), onSuccess: () => invalider() });
}

/** Retire l'adresse où le résident est avisé, puis invalide les demandes (ADR 0171). */
export function useRetirerAvis(): UseMutationResult<void, Error, string> {
  const gateway = useTraiteurGateway();
  const invalider = useInvaliderDemandes();
  return useMutation({ mutationFn: (demandeId: string) => gateway.retirerAvis(demandeId), onSuccess: () => invalider() });
}

/** Décision du chef (accepter, refuser, demander une précision), puis invalide les demandes. */
export function useDeciderDemande(): UseMutationResult<void, Error, DecisionDemande> {
  const gateway = useTraiteurGateway();
  const invalider = useInvaliderDemandes();
  return useMutation({ mutationFn: (decision: DecisionDemande) => gateway.decider(decision), onSuccess: () => invalider() });
}

/** Marque une demande acceptée comme servie (sortie d'inventaire), puis invalide les demandes. */
export function useServirDemande(): UseMutationResult<void, Error, string> {
  const gateway = useTraiteurGateway();
  const invalider = useInvaliderDemandes();
  return useMutation({ mutationFn: (demandeId: string) => gateway.servir(demandeId), onSuccess: () => invalider() });
}

/** Chiffre une proposition au site et à la date de la demande, sans rien enregistrer. */
export function useEstimerProposition(): UseMutationResult<CoutEstime, Error, DemandeEstimation> {
  const gateway = useTraiteurGateway();
  return useMutation({ mutationFn: (demande: DemandeEstimation) => gateway.estimer(demande) });
}

/** Remplace le délai minimal et l'avis au résident sur la version lue, puis invalide les paramètres et les références. */
export function useRemplacerParametresTraiteur():
UseMutationResult<void, Error, { readonly saisie: SaisieParametresTraiteur; readonly version: number }> {
  const gateway = useTraiteurGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ saisie, version }) => gateway.remplacerParametres(saisie, version),
    onSuccess: async () => {
      await Promise.all([client.invalidateQueries({ queryKey: clesTraiteur.parametres(session.locataire()) }),
        client.invalidateQueries({ queryKey: clesTraiteur.references(session.locataire()) })]);
    } });
}

/** Relit la version courante des paramètres (après un conflit), sans effacer la saisie. */
export function useRechargerParametresTraiteur(): UseMutationResult<ParametresTraiteur, Error, void> {
  const gateway = useTraiteurGateway();
  return useMutation({ mutationFn: () => gateway.lireParametres() });
}

/** Catégorie d'imputation et forfaits par type des services servis, et leur version (ADR 0176). */
export function useImputationTraiteur(): UseQueryResult<ImputationTraiteur> {
  const gateway = useTraiteurGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTraiteur.imputation(session.locataire()), queryFn: () => gateway.lireImputation() });
}

/** Remplace l'imputation sur la version lue, puis invalide l'imputation. */
export function useRemplacerImputationTraiteur():
UseMutationResult<void, Error, { readonly saisie: SaisieImputationTraiteur; readonly version: number }> {
  const gateway = useTraiteurGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ saisie, version }) => gateway.remplacerImputation(saisie, version),
    onSuccess: async () => { await client.invalidateQueries({ queryKey: clesTraiteur.imputation(session.locataire()) }); } });
}

/** Relit la version courante de l'imputation (après un conflit), sans effacer la saisie. */
export function useRechargerImputationTraiteur(): UseMutationResult<ImputationTraiteur, Error, void> {
  const gateway = useTraiteurGateway();
  return useMutation({ mutationFn: () => gateway.lireImputation() });
}
