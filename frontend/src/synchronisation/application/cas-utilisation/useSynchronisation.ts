import { useMutation, useQuery, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useEffect, useSyncExternalStore } from "react";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { ChoixConflit, EtatSynchronisation, SiteSynchronisable } from "../../domaine/modele/Synchronisation";
import {
  useFileSynchronisation, type CompteSaisi, type CongelationSaisie, type ConstatSaisi, type LotSaisi, type ProductionSaisie,
  type SortieSaisie, type SurplusSaisi,
} from "./useFileSynchronisation";

/** État partagé de la file (bandeau, écran) ; chaque changement rend de nouveau les abonnés. */
export function useEtatSynchronisation(): EtatSynchronisation {
  const file = useFileSynchronisation();
  return useSyncExternalStore(file.abonner, file.instantane);
}

/**
 * Cycle de la file calé sur la session : ouverte au montage, fermée à la fermeture de la session (déconnexion ou expiration), où
 * le stockage du tenant est effacé s'il ne garde aucune saisie à rejouer. Le démontage seul ne ferme rien.
 */
export function useCycleSynchronisation(): void {
  const file = useFileSynchronisation();
  const session = useSession();
  useEffect(() => {
    void file.demarrer();
    return session.abonner(() => { void (session.estOuverte() ? file.demarrer() : file.fermer()); });
  }, [file, session]);
}

/** Sites dont la personne peut télécharger les données ; clé préfixée du tenant. */
export function useSitesSynchronisation(): UseQueryResult<readonly SiteSynchronisable[]> {
  const file = useFileSynchronisation();
  const session = useSession();
  return useQuery({ queryKey: ["synchronisation", session.locataire(), "sites"], queryFn: () => file.sites() });
}

/** Télécharge les données d'un site (en ligne). */
export function useTelechargerSite(): UseMutationResult<void, Error, string> {
  const file = useFileSynchronisation();
  return useMutation({ mutationFn: (siteId: string) => file.telecharger(siteId) });
}

/** Rejoue tout de suite les saisies en attente (« Synchroniser », « Réessayer »). */
export function useSynchroniser(): UseMutationResult<void, Error, void> {
  const file = useFileSynchronisation();
  return useMutation({ mutationFn: () => file.synchroniser() });
}

/**
 * Une saisie s'écrit dans la file chiffrée de la tablette, sans réseau : la mutation ne doit pas attendre le retour du réseau
 * comme le fait TanStack Query par défaut (`networkMode: "online"`), sinon le bouton reste bloqué hors ligne.
 */
const LOCALE = { networkMode: "always" } as const;

export function useSaisirConstat(): UseMutationResult<void, Error, { readonly constat: ConstatSaisi; readonly designation: string }> {
  const file = useFileSynchronisation();
  return useMutation({ ...LOCALE, mutationFn: ({ constat, designation }) => file.saisirConstat(constat, designation) });
}

export function useSaisirCompte(): UseMutationResult<void, Error, { readonly compte: CompteSaisi; readonly designation: string }> {
  const file = useFileSynchronisation();
  return useMutation({ ...LOCALE, mutationFn: ({ compte, designation }) => file.saisirCompte(compte, designation) });
}

/** Saisie hors ligne d'un registre (VF-40) : production, surplus, mise au congélateur, sortie, lot. */
export interface SaisieRegistre {
  readonly designation: string;
  readonly saisie:
    | { readonly type: "PRODUCTION_REPAS"; readonly production: ProductionSaisie }
    | { readonly type: "SURPLUS_REPAS"; readonly surplus: SurplusSaisi }
    | { readonly type: "CONGELATION_SURPLUS"; readonly congelation: CongelationSaisie }
    | { readonly type: "SORTIE_CONGELATION"; readonly sortie: SortieSaisie }
    | { readonly type: "INSCRIPTION_LOT"; readonly lot: LotSaisi };
}

export function useSaisirRegistre(): UseMutationResult<void, Error, SaisieRegistre> {
  const file = useFileSynchronisation();
  return useMutation({ ...LOCALE, mutationFn: ({ saisie, designation }) => {
    switch (saisie.type) {
      case "PRODUCTION_REPAS": return file.saisirProduction(saisie.production, designation);
      case "SURPLUS_REPAS": return file.saisirSurplus(saisie.surplus, designation);
      case "CONGELATION_SURPLUS": return file.saisirCongelation(saisie.congelation, designation);
      case "SORTIE_CONGELATION": return file.saisirSortie(saisie.sortie, designation);
      case "INSCRIPTION_LOT": return file.saisirLot(saisie.lot, designation);
    }
  } });
}

export function useResoudreConflit(): UseMutationResult<void, Error, { readonly operationId: string; readonly choix: ChoixConflit }> {
  const file = useFileSynchronisation();
  return useMutation({ ...LOCALE, mutationFn: ({ operationId, choix }) => file.resoudre(operationId, choix) });
}

export function useRetirerSaisie(): UseMutationResult<void, Error, string> {
  const file = useFileSynchronisation();
  return useMutation({ ...LOCALE, mutationFn: (operationId: string) => file.retirer(operationId) });
}
