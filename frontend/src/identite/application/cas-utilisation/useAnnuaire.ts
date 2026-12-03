import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  CorrespondanceGroupe, NouvelleCorrespondance, NouvellePlage, PageListe, ParametresAnnuaire, PlageReseau, SaisieParametresAnnuaire,
} from "../../domaine/modele/Annuaire";
import { clesIdentite } from "../cle/clesIdentite";
import { useAnnuaireGateway } from "./useAnnuaireGateway";

/** Relecture d'une clé du tenant après une écriture. */
function useRelecture(cle: (locataire: string) => readonly string[]): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: cle(session.locataire()) });
}

export function useParametresAnnuaire(): UseQueryResult<ParametresAnnuaire> {
  const gateway = useAnnuaireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.annuaire(session.locataire()), queryFn: () => gateway.lireParametres() });
}

/** Saisie des paramètres sur la version lue (ADR 0040). */
export interface SaisieAnnuaireSurVersion {
  readonly saisie: SaisieParametresAnnuaire;
  readonly version: number;
}

export function useDefinirParametresAnnuaire(): UseMutationResult<void, Error, SaisieAnnuaireSurVersion> {
  const gateway = useAnnuaireGateway();
  return useMutation({ mutationFn: ({ saisie, version }: SaisieAnnuaireSurVersion) => gateway.definirParametres(saisie, version),
    onSuccess: useRelecture(clesIdentite.annuaire) });
}

/** Relit la version courante après une édition concurrente (EF-03) : jamais servie du cache, puisque c'est elle qui a changé. */
export function useRechargerParametresAnnuaire(): UseMutationResult<ParametresAnnuaire, Error, void> {
  const gateway = useAnnuaireGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: () => client.query({ queryKey: clesIdentite.annuaire(session.locataire()),
    queryFn: () => gateway.lireParametres(), staleTime: 0 }) });
}

export function useCorrespondancesGroupe(page: number): UseQueryResult<PageListe<CorrespondanceGroupe>> {
  const gateway = useAnnuaireGateway();
  const session = useSession();
  return useQuery({ queryKey: [...clesIdentite.correspondancesGroupe(session.locataire()), "page", page],
    queryFn: () => gateway.listerCorrespondances(page) });
}

export function useAjouterCorrespondance(): UseMutationResult<string, Error, NouvelleCorrespondance> {
  const gateway = useAnnuaireGateway();
  return useMutation({ mutationFn: (nouvelle: NouvelleCorrespondance) => gateway.ajouterCorrespondance(nouvelle),
    onSuccess: useRelecture(clesIdentite.correspondancesGroupe) });
}

export function useRetirerCorrespondance(): UseMutationResult<void, Error, string> {
  const gateway = useAnnuaireGateway();
  return useMutation({ mutationFn: (id: string) => gateway.retirerCorrespondance(id),
    onSuccess: useRelecture(clesIdentite.correspondancesGroupe) });
}

export function usePlagesReseau(page: number): UseQueryResult<PageListe<PlageReseau>> {
  const gateway = useAnnuaireGateway();
  const session = useSession();
  return useQuery({ queryKey: [...clesIdentite.plagesReseau(session.locataire()), "page", page],
    queryFn: () => gateway.listerPlages(page) });
}

export function useAjouterPlage(): UseMutationResult<string, Error, NouvellePlage> {
  const gateway = useAnnuaireGateway();
  return useMutation({ mutationFn: (nouvelle: NouvellePlage) => gateway.ajouterPlage(nouvelle),
    onSuccess: useRelecture(clesIdentite.plagesReseau) });
}

export function useRetirerPlage(): UseMutationResult<void, Error, string> {
  const gateway = useAnnuaireGateway();
  return useMutation({ mutationFn: (id: string) => gateway.retirerPlage(id), onSuccess: useRelecture(clesIdentite.plagesReseau) });
}

/** Retire le second facteur d'un utilisateur (VM-06, V2.5) ; rien n'est en cache côté client. */
export function useReinitialiserSecondFacteur(): UseMutationResult<void, Error, string> {
  const gateway = useAnnuaireGateway();
  return useMutation({ mutationFn: (utilisateur: string) => gateway.reinitialiserSecondFacteur(utilisateur) });
}
