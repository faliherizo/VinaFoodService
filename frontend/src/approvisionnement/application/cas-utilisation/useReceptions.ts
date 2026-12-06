import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { PageListe } from "../../domaine/modele/Commande";
import type { BonLivraison, FiltresReceptions, MotifRetour, Reception, ReceptionResume, SaisieConstat } from "../../domaine/modele/Reception";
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
  | { readonly nature: "attestation"; readonly version: number };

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
          return gateway.attesterReception(commandeId, action.version);
      }
    },
    onSuccess: () => client.invalidateQueries({ queryKey: clesApprovisionnement.receptions(session.locataire()) }),
  });
}
