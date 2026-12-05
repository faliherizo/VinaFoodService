import {
  keepPreviousData, useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult,
} from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  DenreeProposee, FicheRecette, FiltresBottin, NouvelleRecette, PageListe, Recette, RecetteResume, References, SaisieBrouillon,
  Substitutions, VersionRecette,
} from "../../domaine/modele/Recette";
import type { RecetteGateway } from "../port/RecetteGateway";
import { clesRecette } from "../cle/clesRecette";
import { useRecetteGateway } from "./useRecetteGateway";

/** Longueur minimale du texte de recherche d'une denrée (CA-15). */
export const RECHERCHE_MINIMALE = 2;

/** Types de plat, modes de cuisson, ustensiles, unités et allergènes du tenant. */
export function useReferences(): UseQueryResult<References> {
  const gateway = useRecetteGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRecette.references(session.locataire()), queryFn: () => gateway.lireReferences() });
}

/** Denrées proposées pour un texte ; aucune requête sous deux caractères. */
export function useDenreesProposees(recherche: string): UseQueryResult<readonly DenreeProposee[]> {
  const gateway = useRecetteGateway();
  const session = useSession();
  const texte = recherche.trim();
  return useQuery({ queryKey: clesRecette.denrees(session.locataire(), texte), queryFn: () => gateway.proposerDenrees(texte),
    enabled: texte.length >= RECHERCHE_MINIMALE });
}

export function useBottin(filtres: FiltresBottin, page: number): UseQueryResult<PageListe<RecetteResume>> {
  const gateway = useRecetteGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRecette.bottin(session.locataire(), filtres, page), queryFn: () => gateway.listerRecettes(filtres, page) });
}

export function useRecette(id: string): UseQueryResult<Recette> {
  const gateway = useRecetteGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRecette.recette(session.locataire(), id), queryFn: () => gateway.lireRecette(id) });
}

/**
 * Version mise à l'échelle, avec les composantes choisies (EF-02) ; la précédente reste affichée pendant le recalcul (aucun tableau
 * vide entre deux portions ou deux choix).
 */
export function useVersion(id: string, numero: number, portions: number | null,
                           substitutions: Substitutions): UseQueryResult<VersionRecette> {
  const gateway = useRecetteGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRecette.version(session.locataire(), id, numero, { portions, substitutions }),
    queryFn: () => gateway.lireVersion(id, numero, portions, substitutions), placeholderData: keepPreviousData });
}

/** Invalide toutes les recettes du tenant : une écriture change le bottin, la recette et ses versions. */
export function useRechargerRecettes(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesRecette.tout(session.locataire()) });
}

type Ecriture<T, R> = (gateway: RecetteGateway, saisie: T) => Promise<R>;

function useEcriture<T, R>(ecriture: Ecriture<T, R>): UseMutationResult<R, Error, T> {
  const gateway = useRecetteGateway();
  const recharger = useRechargerRecettes();
  return useMutation({ mutationFn: (saisie: T) => ecriture(gateway, saisie), onSuccess: recharger });
}

/** Saisie accompagnée de la version d'agrégat lue (ADR 0040). */
export interface Versionnee<T> {
  readonly saisie: T;
  readonly version: number;
}

export function useCreerRecette(): UseMutationResult<string, Error, NouvelleRecette> {
  return useEcriture((gateway, nouvelle: NouvelleRecette) => gateway.creerRecette(nouvelle));
}

export function useModifierFiche(id: string): UseMutationResult<void, Error, Versionnee<FicheRecette>> {
  return useEcriture((gateway, { saisie, version }: Versionnee<FicheRecette>) => gateway.modifierFiche(id, saisie, version));
}

/** Saisie : la version d'agrégat lue ; rend le numéro du brouillon ouvert. */
export function useOuvrirVersion(id: string): UseMutationResult<number, Error, number> {
  return useEcriture((gateway, version: number) => gateway.ouvrirVersion(id, version));
}

export function useModifierBrouillon(id: string): UseMutationResult<void, Error, Versionnee<SaisieBrouillon>> {
  return useEcriture((gateway, { saisie, version }: Versionnee<SaisieBrouillon>) => gateway.modifierBrouillon(id, saisie, version));
}

/** Saisie : la version d'agrégat lue. */
export function useActiverBrouillon(id: string): UseMutationResult<void, Error, number> {
  return useEcriture((gateway, version: number) => gateway.activerBrouillon(id, version));
}
