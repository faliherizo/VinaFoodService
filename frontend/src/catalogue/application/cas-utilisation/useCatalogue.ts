import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  Denree, DenreeResume, FiltresCatalogue, ModificationDenree, NouvelArticle, NouvelleDenree, PageListe, References, SaisieConversion,
  SaisieValeursNutritives,
} from "../../domaine/modele/Denree";
import type { CatalogueGateway } from "../port/CatalogueGateway";
import { clesCatalogue } from "../cle/clesCatalogue";
import { useCatalogueGateway } from "./useCatalogueGateway";

/** Catégories, unités, allergènes (catalogues désignés par le tenant) et fournisseurs. */
export function useReferences(): UseQueryResult<References> {
  const gateway = useCatalogueGateway();
  const session = useSession();
  return useQuery({ queryKey: clesCatalogue.references(session.locataire()), queryFn: () => gateway.lireReferences() });
}

/** Page de denrées selon les filtres, appliqués par le serveur. */
export function useDenrees(filtres: FiltresCatalogue, page: number): UseQueryResult<PageListe<DenreeResume>> {
  const gateway = useCatalogueGateway();
  const session = useSession();
  return useQuery({ queryKey: clesCatalogue.page(session.locataire(), filtres, page), queryFn: () => gateway.listerDenrees(filtres, page) });
}

export function useDenree(id: string): UseQueryResult<Denree> {
  const gateway = useCatalogueGateway();
  const session = useSession();
  return useQuery({ queryKey: clesCatalogue.denree(session.locataire(), id), queryFn: () => gateway.lireDenree(id) });
}

function useInvaliderDenrees(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesCatalogue.denrees(session.locataire()) });
}

/** Crée une denrée puis invalide les denrées du tenant. */
export function useCreerDenree(): UseMutationResult<string, Error, NouvelleDenree> {
  const gateway = useCatalogueGateway();
  const invalider = useInvaliderDenrees();
  return useMutation({ mutationFn: (nouvelle: NouvelleDenree) => gateway.creerDenree(nouvelle), onSuccess: invalider });
}

/** Saisie accompagnée de la version lue de la denrée (ADR 0040). */
export interface Versionnee<T> {
  readonly saisie: T;
  readonly version: number;
}

type Ecriture<T, R> = (gateway: CatalogueGateway, id: string, saisie: Versionnee<T>) => Promise<R>;

/** Écriture sur une denrée, sur la version lue ; invalide ensuite les denrées du tenant (fiche et listes). */
function useEcriture<T, R>(id: string, ecriture: Ecriture<T, R>): UseMutationResult<R, Error, Versionnee<T>> {
  const gateway = useCatalogueGateway();
  const invalider = useInvaliderDenrees();
  return useMutation({ mutationFn: (saisie: Versionnee<T>) => ecriture(gateway, id, saisie), onSuccess: invalider });
}

export function useModifierDenree(id: string): UseMutationResult<void, Error, Versionnee<ModificationDenree>> {
  return useEcriture(id, (gateway, denree, { saisie, version }) => gateway.modifierDenree(denree, saisie, version));
}

export function useDefinirValeursNutritives(id: string): UseMutationResult<void, Error, Versionnee<SaisieValeursNutritives>> {
  return useEcriture(id, (gateway, denree, { saisie, version }) => gateway.definirValeursNutritives(denree, saisie, version));
}

export function useDefinirConversions(id: string): UseMutationResult<void, Error, Versionnee<readonly SaisieConversion[]>> {
  return useEcriture(id, (gateway, denree, { saisie, version }) => gateway.definirConversions(denree, saisie, version));
}

export function useAjouterArticle(id: string): UseMutationResult<string, Error, Versionnee<NouvelArticle>> {
  return useEcriture(id, (gateway, denree, { saisie, version }) => gateway.ajouterArticle(denree, saisie, version));
}

/** Saisie : l'identifiant de l'article retiré. */
export function useRetirerArticle(id: string): UseMutationResult<void, Error, Versionnee<string>> {
  return useEcriture(id, (gateway, denree, { saisie, version }) => gateway.retirerArticle(denree, saisie, version));
}

/** Saisie vide : le retrait ne porte que la version lue. */
export function useRetirerDenree(id: string): UseMutationResult<void, Error, Versionnee<null>> {
  return useEcriture(id, (gateway, denree, { version }) => gateway.retirerDenree(denree, version));
}

/** Relit la fiche à la demande, après une édition concurrente (EF-03) : jamais servie du cache. */
export function useRechargerDenree(id: string): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesCatalogue.denree(session.locataire(), id) });
}
