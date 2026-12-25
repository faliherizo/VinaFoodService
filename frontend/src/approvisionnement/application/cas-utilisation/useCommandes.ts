import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type {
  Canal, Commande, CommandeResume, FiltresCommandes, Fournisseur, PageListe, Preparation, SaisieAvenant, Site, Unite,
} from "../../domaine/modele/Commande";
import { clesApprovisionnement } from "../cle/clesApprovisionnement";
import { useApprovisionnementGateway } from "./useApprovisionnementGateway";

export function useSitesApprovisionnement(): UseQueryResult<readonly Site[]> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  return useQuery({ queryKey: clesApprovisionnement.sites(session.locataire()), queryFn: () => gateway.listerSites() });
}

export function useUnites(): UseQueryResult<readonly Unite[]> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  return useQuery({ queryKey: clesApprovisionnement.unites(session.locataire()), queryFn: () => gateway.listerUnites() });
}

/** Fournisseurs sous contrat du site au jour donné (vide : aujourd'hui, selon le serveur) ; rien n'est demandé sans site. */
export function useFournisseursDuSite(siteId: string, jour: string): UseQueryResult<readonly Fournisseur[]> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  return useQuery({ queryKey: clesApprovisionnement.fournisseurs(session.locataire(), siteId, jour),
    queryFn: () => gateway.listerFournisseurs(siteId, jour), enabled: siteId !== "" });
}

export function useCommandes(filtres: FiltresCommandes, page: number): UseQueryResult<PageListe<CommandeResume>> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  return useQuery({ queryKey: clesApprovisionnement.pageCommandes(session.locataire(), filtres, page),
    queryFn: () => gateway.listerCommandes(filtres, page) });
}

export function useCommande(id: string): UseQueryResult<Commande> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  return useQuery({ queryKey: clesApprovisionnement.commande(session.locataire(), id), queryFn: () => gateway.lireCommande(id) });
}

/** Prépare une commande et rend son identifiant ; la liste est relue. */
export function usePreparerCommande(): UseMutationResult<string, Error, Preparation> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: (preparation: Preparation) => gateway.preparerCommande(preparation),
    onSuccess: () => client.invalidateQueries({ queryKey: clesApprovisionnement.commandes(session.locataire()) }) });
}

/**
 * Action sur une commande, toujours sur la version lue ; la commande et la liste sont relues ensuite (la clé de la commande est sous
 * celle des commandes). Confirmation, annulation, avenant et renvoi : VF-92.
 */
export type TransitionCommande =
  | { readonly nature: "quantite"; readonly denreeId: string; readonly quantite: number; readonly version: number }
  | { readonly nature: "soumission"; readonly version: number }
  | { readonly nature: "validation"; readonly version: number }
  | { readonly nature: "retour"; readonly commentaire: string; readonly version: number }
  | { readonly nature: "confirmation"; readonly version: number }
  | { readonly nature: "annulation"; readonly motif: string; readonly version: number }
  | { readonly nature: "avenant"; readonly saisie: SaisieAvenant; readonly version: number }
  | { readonly nature: "renvoi"; readonly version: number };

export function useTransitionCommande(id: string): UseMutationResult<void, Error, TransitionCommande> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (transition: TransitionCommande) => {
      switch (transition.nature) {
        case "quantite":
          return gateway.modifierQuantite(id, transition.denreeId, transition.quantite, transition.version);
        case "soumission":
          return gateway.soumettreCommande(id, transition.version);
        case "validation":
          return gateway.validerCommande(id, transition.version);
        case "retour":
          return gateway.retournerCommande(id, transition.commentaire, transition.version);
        case "confirmation":
          return gateway.confirmerCommande(id, transition.version);
        case "annulation":
          return gateway.annulerCommande(id, transition.motif, transition.version);
        case "avenant":
          return gateway.etablirAvenant(id, transition.saisie, transition.version).then(() => undefined);
        case "renvoi":
          return gateway.renvoyerBon(id, transition.version);
      }
    },
    onSuccess: () => client.invalidateQueries({ queryKey: clesApprovisionnement.commandes(session.locataire()) }),
  });
}

/** Bon de commande PDF dans la langue demandée. */
export function useTelechargerBon(id: string): UseMutationResult<FichierTelecharge, Error, string> {
  const gateway = useApprovisionnementGateway();
  return useMutation({ mutationFn: (langue: string) => gateway.telechargerBon(id, langue) });
}

/** Canal d'envoi du fournisseur ; rien n'est demandé sans fournisseur. */
export function useCanal(fournisseurId: string): UseQueryResult<Canal> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  return useQuery({ queryKey: clesApprovisionnement.canal(session.locataire(), fournisseurId),
    queryFn: () => gateway.lireCanal(fournisseurId), enabled: fournisseurId !== "" });
}

interface ReglageCanal {
  readonly courriel: string;
  readonly version: number;
}

export function useReglerCanal(fournisseurId: string): UseMutationResult<void, Error, ReglageCanal> {
  const gateway = useApprovisionnementGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ courriel, version }: ReglageCanal) => gateway.reglerCanal(fournisseurId, courriel, version),
    onSuccess: () => client.invalidateQueries({ queryKey: clesApprovisionnement.canal(session.locataire(), fournisseurId) }) });
}
