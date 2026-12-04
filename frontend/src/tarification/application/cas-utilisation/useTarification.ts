import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  Contrat, ContratDetail, FiltresListes, LignePrix, ListePrix, ListePrixDetail, NouveauContrat, NouveauPrixConvenu, NouvelleListe,
  PageListe, ParametresTarification, References, ResultatChargement, ResumeQuarantaine, StatutLigne,
} from "../../domaine/modele/Tarification";
import type { TarificationGateway } from "../port/TarificationGateway";
import { clesTarification } from "../cle/clesTarification";
import { useTarificationGateway } from "./useTarificationGateway";

/** Fournisseurs et sites du tenant. */
export function useReferences(): UseQueryResult<References> {
  const gateway = useTarificationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTarification.references(session.locataire()), queryFn: () => gateway.lireReferences() });
}

export function useParametres(): UseQueryResult<ParametresTarification> {
  const gateway = useTarificationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTarification.parametres(session.locataire()), queryFn: () => gateway.lireParametres() });
}

export function useResumeQuarantaine(): UseQueryResult<ResumeQuarantaine> {
  const gateway = useTarificationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTarification.quarantaine(session.locataire()), queryFn: () => gateway.lireResumeQuarantaine() });
}

export function useListes(filtres: FiltresListes, page: number): UseQueryResult<PageListe<ListePrix>> {
  const gateway = useTarificationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTarification.listes(session.locataire(), filtres, page), queryFn: () => gateway.listerListes(filtres, page) });
}

export function useListe(id: string): UseQueryResult<ListePrixDetail> {
  const gateway = useTarificationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTarification.liste(session.locataire(), id), queryFn: () => gateway.lireListe(id) });
}

export function useLignes(id: string, statut: StatutLigne | "", page: number): UseQueryResult<PageListe<LignePrix>> {
  const gateway = useTarificationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTarification.lignes(session.locataire(), id, statut, page),
    queryFn: () => gateway.listerLignes(id, statut, page) });
}

export function useContrats(fournisseurId: string, page: number): UseQueryResult<PageListe<Contrat>> {
  const gateway = useTarificationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTarification.contrats(session.locataire(), fournisseurId, page),
    queryFn: () => gateway.listerContrats(fournisseurId, page) });
}

export function useContrat(id: string): UseQueryResult<ContratDetail> {
  const gateway = useTarificationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesTarification.contrat(session.locataire(), id), queryFn: () => gateway.lireContrat(id) });
}

/** Invalide toutes les données de tarification du tenant : une écriture change listes, lignes, résumé ou contrats. */
export function useRechargerTarification(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesTarification.tout(session.locataire()) });
}

type Ecriture<T, R> = (gateway: TarificationGateway, saisie: T) => Promise<R>;

function useEcriture<T, R>(ecriture: Ecriture<T, R>): UseMutationResult<R, Error, T> {
  const gateway = useTarificationGateway();
  const recharger = useRechargerTarification();
  return useMutation({ mutationFn: (saisie: T) => ecriture(gateway, saisie), onSuccess: recharger });
}

/** Saisie accompagnée de la version lue de la ressource (ADR 0040). */
export interface Versionnee<T> {
  readonly saisie: T;
  readonly version: number;
}

export function useChargerListe(): UseMutationResult<ResultatChargement, Error, NouvelleListe> {
  return useEcriture((gateway, nouvelle: NouvelleListe) => gateway.chargerListe(nouvelle));
}

/** Saisie : le seuil tel que tapé ; le serveur le valide (1 à 1 000 %). */
export function useRemplacerParametres(): UseMutationResult<void, Error, Versionnee<string>> {
  return useEcriture((gateway, { saisie, version }: Versionnee<string>) => gateway.remplacerParametres(saisie, version));
}

/** Saisie : le numéro de la ligne acceptée. */
export function useAccepterLigne(id: string): UseMutationResult<void, Error, Versionnee<number>> {
  return useEcriture((gateway, { saisie, version }: Versionnee<number>) => gateway.accepterLigne(id, saisie, version));
}

export interface Rejet {
  readonly numero: number;
  readonly motif: string;
}

export function useRejeterLigne(id: string): UseMutationResult<void, Error, Versionnee<Rejet>> {
  return useEcriture((gateway, { saisie, version }: Versionnee<Rejet>) => gateway.rejeterLigne(id, saisie.numero, saisie.motif, version));
}

export function useCreerContrat(): UseMutationResult<string, Error, NouveauContrat> {
  return useEcriture((gateway, nouveau: NouveauContrat) => gateway.creerContrat(nouveau));
}

export function useAjouterPrixConvenu(id: string): UseMutationResult<string, Error, Versionnee<NouveauPrixConvenu>> {
  return useEcriture((gateway, { saisie, version }: Versionnee<NouveauPrixConvenu>) => gateway.ajouterPrixConvenu(id, saisie, version));
}
