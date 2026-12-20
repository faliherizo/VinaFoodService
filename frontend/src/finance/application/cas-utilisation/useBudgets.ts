import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  Budget, CompteAPayer, Consommation, EtatImputation, ImputationEnReprise, DetailBudget, Ecriture, FiltreEcritures, FiltreListeBudgets, FiltresBudgets, PageBudgets, Previsionnel,
  ParametresDevise, ReferencesBudgets, SaisieBudget, SaisieDebours, SaisieParametresBudget, SaisieTauxChange, TauxChange,
} from "../../domaine/modele/Budgets";
import { clesBudgets } from "../cle/clesBudgets";
import { clesFinance } from "../cle/clesFinance";
import { useBudgetsGateway } from "./useBudgetsGateway";

/** Exercice et semaine du jour, sites de la portée et leur prestataire, fréquences, seuils et fraîcheur des écritures. */
export function useReferencesBudgets(): UseQueryResult<ReferencesBudgets> {
  const gateway = useBudgetsGateway();
  const session = useSession();
  return useQuery({ queryKey: clesBudgets.references(session.locataire()), queryFn: () => gateway.lireReferences() });
}

export function useConsommation(filtres: FiltresBudgets): UseQueryResult<Consommation> {
  const gateway = useBudgetsGateway();
  const session = useSession();
  return useQuery({ queryKey: clesBudgets.consommation(session.locataire(), filtres), queryFn: () => gateway.lireConsommation(filtres) });
}

export function usePrevisionnel(semaine: string, siteId: string): UseQueryResult<Previsionnel> {
  const gateway = useBudgetsGateway();
  const session = useSession();
  return useQuery({ queryKey: clesBudgets.previsionnel(session.locataire(), semaine, siteId), queryFn: () => gateway.lirePrevisionnel(semaine, siteId) });
}

export function useListeBudgets(filtre: FiltreListeBudgets, page: number): UseQueryResult<PageBudgets<Budget>> {
  const gateway = useBudgetsGateway();
  const session = useSession();
  return useQuery({ queryKey: clesBudgets.liste(session.locataire(), filtre, page), queryFn: () => gateway.listerBudgets(filtre, page) });
}

export function useBudget(id: string): UseQueryResult<DetailBudget> {
  const gateway = useBudgetsGateway();
  const session = useSession();
  return useQuery({ queryKey: clesBudgets.budget(session.locataire(), id), queryFn: () => gateway.lireBudget(id) });
}

export function useEcritures(filtre: FiltreEcritures, page: number): UseQueryResult<PageBudgets<Ecriture>> {
  const gateway = useBudgetsGateway();
  const session = useSession();
  return useQuery({ queryKey: clesBudgets.ecritures(session.locataire(), filtre, page), queryFn: () => gateway.listerEcritures(filtre, page) });
}

export function useComptesAPayer(exercice: number, siteId: string, page: number): UseQueryResult<PageBudgets<CompteAPayer>> {
  const gateway = useBudgetsGateway();
  const session = useSession();
  return useQuery({ queryKey: clesBudgets.comptes(session.locataire(), exercice, siteId, page),
    queryFn: () => gateway.listerComptesAPayer(exercice, siteId, page) });
}

/** Toute écriture change la consommation, les listes et les seuils affichés : tous les budgets du tenant sont relus. */
function useRelireBudgets(): () => Promise<void> {
  const client = useQueryClient();
  const session = useSession();
  return () => client.invalidateQueries({ queryKey: clesBudgets.tout(session.locataire()) });
}

export function useCreerBudget(): UseMutationResult<{ readonly id: string }, Error, SaisieBudget> {
  const gateway = useBudgetsGateway();
  const relire = useRelireBudgets();
  return useMutation({ mutationFn: (saisie: SaisieBudget) => gateway.creerBudget(saisie), onSuccess: relire });
}

export function useReviserBudget(): UseMutationResult<void, Error, { readonly id: string; readonly montants: readonly string[];
  readonly version: number }> {
  const gateway = useBudgetsGateway();
  const relire = useRelireBudgets();
  return useMutation({ mutationFn: ({ id, montants, version }) => gateway.reviserBudget(id, montants, version), onSuccess: relire });
}

export function useApprouverBudget(): UseMutationResult<void, Error, { readonly id: string; readonly version: number }> {
  const gateway = useBudgetsGateway();
  const relire = useRelireBudgets();
  return useMutation({ mutationFn: ({ id, version }) => gateway.approuverBudget(id, version), onSuccess: relire });
}

export function useSaisirPrevisionnel(): UseMutationResult<void, Error, { readonly siteId: string; readonly semaine: string;
  readonly montant: string }> {
  const gateway = useBudgetsGateway();
  const relire = useRelireBudgets();
  return useMutation({ mutationFn: ({ siteId, semaine, montant }) => gateway.saisirPrevisionnel(siteId, semaine, montant), onSuccess: relire });
}

export function useSaisirDebours(): UseMutationResult<{ readonly id: string }, Error, { readonly factureId: string;
  readonly saisie: SaisieDebours }> {
  const gateway = useBudgetsGateway();
  const relire = useRelireBudgets();
  return useMutation({ mutationFn: ({ factureId, saisie }) => gateway.saisirDebours(factureId, saisie), onSuccess: relire });
}

export function useRemplacerParametresBudget(): UseMutationResult<void, Error, { readonly saisie: SaisieParametresBudget;
  readonly version: number }> {
  const gateway = useBudgetsGateway();
  const relire = useRelireBudgets();
  return useMutation({ mutationFn: ({ saisie, version }) => gateway.remplacerParametres(saisie, version), onSuccess: relire });
}

/** File de reprise des imputations (VF-41) : relue après chaque relance. */
export function useImputationsEnReprise(etat: EtatImputation | "", page: number): UseQueryResult<PageBudgets<ImputationEnReprise>> {
  const gateway = useBudgetsGateway();
  const session = useSession();
  return useQuery({ queryKey: clesBudgets.imputations(session.locataire(), etat, page), queryFn: () => gateway.listerImputations(etat, page) });
}

export function useRelancerImputation(): UseMutationResult<void, Error, string> {
  const gateway = useBudgetsGateway();
  const relire = useRelireBudgets();
  return useMutation({ mutationFn: (id: string) => gateway.relancerImputation(id), onSuccess: relire });
}

/** Devise de tenue et version des paramètres financiers (VF-44, ADR 0172). */
export function useDevises(): UseQueryResult<ParametresDevise> {
  const gateway = useBudgetsGateway();
  const session = useSession();
  return useQuery({ queryKey: clesBudgets.devises(session.locataire()), queryFn: () => gateway.lireDevises() });
}

/** Taux de change du tenant, par page, le plus récent d'abord. */
export function useTauxChange(devise: string, page: number): UseQueryResult<PageBudgets<TauxChange>> {
  const gateway = useBudgetsGateway();
  const session = useSession();
  return useQuery({ queryKey: clesBudgets.tauxChange(session.locataire(), devise, page), queryFn: () => gateway.listerTauxChange(devise, page) });
}

/** Les paramètres financiers sont partagés avec les transferts (seuil) : leur cache est relu aussi. */
export function useRemplacerDeviseTenue(): UseMutationResult<void, Error, { readonly devise: string; readonly parametres: ParametresDevise }> {
  const gateway = useBudgetsGateway();
  const client = useQueryClient();
  const session = useSession();
  const relire = useRelireBudgets();
  return useMutation({ mutationFn: ({ devise, parametres }) => gateway.remplacerDeviseTenue(devise, parametres),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: clesFinance.parametres(session.locataire()) });
      await relire();
    } });
}

export function useAjouterTauxChange(): UseMutationResult<{ readonly id: string }, Error, SaisieTauxChange> {
  const gateway = useBudgetsGateway();
  const relire = useRelireBudgets();
  return useMutation({ mutationFn: (saisie: SaisieTauxChange) => gateway.ajouterTauxChange(saisie), onSuccess: relire });
}
