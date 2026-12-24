import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { PageListe } from "../../domaine/modele/Commande";
import type {
  BonLivraison, FiltresReceptions, LieuStockage, MotifRetour, Reception, ReceptionResume, SaisieConstat, Substitut,
} from "../../domaine/modele/Reception";
import { estRechercheSubstitut } from "../../domaine/regle/receptions";
import { clesApprovisionnement } from "../cle/clesApprovisionnement";
import { useApprovisionnementGateway } from "./useApprovisionnementGateway";

export function useReceptions(filtres: FiltresReceptions, page: number): UseQueryResult<PageListe<ReceptionResume>> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  return useQuery({ queryKey: clesApprovisionnement.pageReceptions(session.locataire(), filtres, page),
    queryFn: () => gateway.listerReceptions(filtres, page) });
}

export function useMotifsRetour(): UseQueryResult<readonly MotifRetour[]> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  return useQuery({ queryKey: clesApprovisionnement.motifsRetour(session.locataire()), queryFn: () => gateway.listerMotifsRetour() });
}

export function useReception(commandeId: string): UseQueryResult<Reception> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  return useQuery({ queryKey: clesApprovisionnement.reception(session.locataire(), commandeId),
    queryFn: () => gateway.lireReception(commandeId) });
}

/** Action sur la réception, sur la version lue (sauf le commencement) ; la réception et la liste sont relues ensuite. */
export type ActionReception =
  | { readonly nature: "commencement"; readonly bon: BonLivraison }
  | { readonly nature: "constat"; readonly denreeId: string; readonly saisie: SaisieConstat; readonly version: number }
  | { readonly nature: "attestation"; readonly version: number; readonly reliquatAttendu: boolean }
  | { readonly nature: "solde"; readonly motif: string; readonly version: number }
  | { readonly nature: "photo"; readonly denreeId: string; readonly fichier: Blob };

export function useActionReception(commandeId: string): UseMutationResult<void, Error, ActionReception> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (action: ActionReception) => {
      switch (action.nature) {
        case "commencement":
          return gateway.commencerReception(commandeId, action.bon);
        case "constat":
          return gateway.constaterArticle(commandeId, action.denreeId, action.saisie, action.version);
        case "attestation":
          return gateway.attesterReception(commandeId, action.version, action.reliquatAttendu);
        case "solde":
          return gateway.solderReliquat(commandeId, action.motif, action.version);
        case "photo":
          return gateway.joindrePhotoConstat(commandeId, action.denreeId, action.fichier);
      }
    },
    onSuccess: () => client.invalidateQueries({ queryKey: clesApprovisionnement.receptions(session.locataire()) }),
  });
}

/** Lieux de stockage du site de la commande (VF-91) ; `actif` faux : rien n'est lu (la route exige de pouvoir recevoir). */
export function useLieuxReception(commandeId: string, actif = true): UseQueryResult<readonly LieuStockage[]> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  return useQuery({ queryKey: clesApprovisionnement.lieuxReception(session.locataire(), commandeId),
    queryFn: () => gateway.listerLieuxReception(commandeId), enabled: actif });
}

/** Substituts proposés par le fournisseur de la commande pour la recherche (2 caractères au moins, sinon rien n'est demandé). */
export function useSubstituts(commandeId: string, recherche: string): UseQueryResult<readonly Substitut[]> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  const texte = recherche.trim();
  return useQuery({ queryKey: clesApprovisionnement.substituts(session.locataire(), commandeId, texte),
    queryFn: () => gateway.rechercherSubstituts(commandeId, texte), enabled: estRechercheSubstitut(texte) });
}

/** Photo d'une non-conformité, lue avec le jeton ; elle ne change jamais. */
export function usePhotoConstat(commandeId: string, photoId: string): UseQueryResult<Blob> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  return useQuery({ queryKey: clesApprovisionnement.photoConstat(session.locataire(), commandeId, photoId),
    queryFn: () => gateway.lirePhotoConstat(commandeId, photoId), staleTime: Infinity });
}
