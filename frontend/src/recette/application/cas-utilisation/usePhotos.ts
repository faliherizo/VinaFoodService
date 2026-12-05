import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { DepotPhoto, Photo } from "../../domaine/modele/Photo";
import { clesRecette } from "../cle/clesRecette";
import type { RecetteGateway } from "../port/RecetteGateway";
import { useRecetteGateway } from "./useRecetteGateway";

/** Photographies d'une recette par rang (EF-07). */
export function usePhotos(id: string): UseQueryResult<readonly Photo[]> {
  const gateway = useRecetteGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRecette.photos(session.locataire(), id), queryFn: () => gateway.listerPhotos(id) });
}

/** Image réencodée, lue avec le jeton de la session (l'API ne sert aucune adresse publique, ADR 0117) ; elle ne change jamais. */
export function useContenuPhoto(id: string, photoId: string): UseQueryResult<Blob> {
  const gateway = useRecetteGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRecette.contenuPhoto(session.locataire(), id, photoId), queryFn: () => gateway.lirePhoto(id, photoId),
    staleTime: Infinity });
}

type EcriturePhoto<T, R> = (gateway: RecetteGateway, saisie: T) => Promise<R>;

/** Une écriture recharge l'album de la recette ; le contenu des autres photographies reste en cache. */
function useEcriturePhoto<T, R>(id: string, ecriture: EcriturePhoto<T, R>): UseMutationResult<R, Error, T> {
  const gateway = useRecetteGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: (saisie: T) => ecriture(gateway, saisie),
    onSuccess: () => client.invalidateQueries({ queryKey: clesRecette.photos(session.locataire(), id), exact: true }) });
}

export function useAjouterPhoto(id: string): UseMutationResult<Photo, Error, DepotPhoto> {
  return useEcriturePhoto(id, (gateway, depot: DepotPhoto) => gateway.ajouterPhoto(id, depot));
}

/** Texte de remplacement d'une photographie, sur sa version lue (ADR 0040). */
export interface TextePhoto {
  readonly photo: Photo;
  readonly texteRemplacement: string;
}

export function useModifierTextePhoto(id: string): UseMutationResult<void, Error, TextePhoto> {
  return useEcriturePhoto(id, (gateway, { photo, texteRemplacement }: TextePhoto) =>
    gateway.modifierTextePhoto(id, photo.id, texteRemplacement, photo.version));
}

/** Le binaire d'une photographie retirée quitte aussi le cache (il y était gardé sans péremption). */
export function useRetirerPhoto(id: string): UseMutationResult<void, Error, Photo> {
  const session = useSession();
  const client = useQueryClient();
  return useEcriturePhoto(id, async (gateway, photo: Photo) => {
    await gateway.retirerPhoto(id, photo.id);
    client.removeQueries({ queryKey: clesRecette.contenuPhoto(session.locataire(), id, photo.id), exact: true });
  });
}
