import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type {
  CommandeAFacturer, ControleHebdomadaire, Demande, DemandeCreee, DetailDemande, EtatDemande, FiltresControle, PageControle,
  ParametresControle, PieceJointe, ReferencesControle, ReponseFournisseur, SaisieDemande, SaisieFacture, SaisieParametresControle,
} from "../../domaine/modele/ControlePrix";
import { clesControlePrix } from "../cle/clesControlePrix";
import { useControlePrixGateway } from "./useControlePrixGateway";

/** Portée, fournisseurs, sites, semaine courante et tolérances du tenant. */
export function useReferencesControle(): UseQueryResult<ReferencesControle> {
  const gateway = useControlePrixGateway();
  const session = useSession();
  return useQuery({ queryKey: clesControlePrix.references(session.locataire()), queryFn: () => gateway.lireReferences() });
}

/** Lignes contrôlées d'une semaine, par page ; rien n'est demandé sans semaine. */
export function useControleHebdomadaire(filtres: FiltresControle, page: number): UseQueryResult<ControleHebdomadaire> {
  const gateway = useControlePrixGateway();
  const session = useSession();
  return useQuery({ queryKey: clesControlePrix.controle(session.locataire(), filtres, page), queryFn: () => gateway.lireControle(filtres, page),
    enabled: filtres.semaine !== "" });
}

/** Commande envoyée à facturer ; rien n'est demandé sans numéro. */
export function useCommandeAFacturer(numero: string): UseQueryResult<CommandeAFacturer> {
  const gateway = useControlePrixGateway();
  const session = useSession();
  return useQuery({ queryKey: clesControlePrix.commande(session.locataire(), numero), queryFn: () => gateway.lireCommande(numero),
    enabled: numero !== "" });
}

export function useDemandes(etat: EtatDemande | "", page: number): UseQueryResult<PageControle<Demande>> {
  const gateway = useControlePrixGateway();
  const session = useSession();
  return useQuery({ queryKey: clesControlePrix.demandes(session.locataire(), etat, page), queryFn: () => gateway.listerDemandes(etat, page) });
}

export function useDemande(id: string): UseQueryResult<DetailDemande> {
  const gateway = useControlePrixGateway();
  const session = useSession();
  return useQuery({ queryKey: clesControlePrix.demande(session.locataire(), id), queryFn: () => gateway.lireDemande(id) });
}

export function useParametresControle(): UseQueryResult<ParametresControle> {
  const gateway = useControlePrixGateway();
  const session = useSession();
  return useQuery({ queryKey: clesControlePrix.parametres(session.locataire()), queryFn: () => gateway.lireParametres() });
}

/** Toute écriture change le contrôle, les demandes et les tolérances affichées : tout le contrôle du tenant est relu. */
function useRelireControle(): () => Promise<void> {
  const client = useQueryClient();
  const session = useSession();
  return () => client.invalidateQueries({ queryKey: clesControlePrix.tout(session.locataire()) });
}

export function useSaisirFacture(): UseMutationResult<{ readonly id: string }, Error, SaisieFacture> {
  const gateway = useControlePrixGateway();
  const relire = useRelireControle();
  return useMutation({ mutationFn: (saisie: SaisieFacture) => gateway.saisirFacture(saisie), onSuccess: relire });
}

export function usePreparerDemande(): UseMutationResult<DemandeCreee, Error, SaisieDemande> {
  const gateway = useControlePrixGateway();
  const relire = useRelireControle();
  return useMutation({ mutationFn: (saisie: SaisieDemande) => gateway.preparerDemande(saisie), onSuccess: relire });
}

/** Transition d'une demande sur la version lue : émission, réponse du fournisseur ou règlement. */
export type Transition = { readonly acte: "emettre" | "regler" } | { readonly acte: "repondre"; readonly reponse: ReponseFournisseur };

export function useTransitionDemande(): UseMutationResult<void, Error, { readonly id: string; readonly version: number; readonly transition: Transition }> {
  const gateway = useControlePrixGateway();
  const relire = useRelireControle();
  return useMutation({
    mutationFn: ({ id, version, transition }) => {
      if (transition.acte === "repondre") return gateway.consignerReponse(id, transition.reponse, version);
      return transition.acte === "emettre" ? gateway.emettre(id, version) : gateway.constaterReglement(id, version);
    },
    onSuccess: relire,
  });
}

export function useRemplacerParametresControle(): UseMutationResult<void, Error, { readonly saisie: SaisieParametresControle;
  readonly version: number }> {
  const gateway = useControlePrixGateway();
  const relire = useRelireControle();
  return useMutation({ mutationFn: ({ saisie, version }) => gateway.remplacerParametres(saisie, version), onSuccess: relire });
}

/** Export CSV du contrôle filtré (VF-41) ; le fichier rendu est enregistré par l'écran. */
export function useExporterControle(): UseMutationResult<FichierTelecharge, Error, FiltresControle> {
  const gateway = useControlePrixGateway();
  return useMutation({ mutationFn: (filtres: FiltresControle) => gateway.exporterControle(filtres) });
}

export function usePiecesJointes(demandeId: string): UseQueryResult<readonly PieceJointe[]> {
  const gateway = useControlePrixGateway();
  const session = useSession();
  return useQuery({ queryKey: clesControlePrix.pieces(session.locataire(), demandeId), queryFn: () => gateway.listerPiecesJointes(demandeId) });
}

export function useJoindrePiece(demandeId: string): UseMutationResult<void, Error, File> {
  const gateway = useControlePrixGateway();
  const client = useQueryClient();
  const session = useSession();
  return useMutation({ mutationFn: (fichier: File) => gateway.joindrePiece(demandeId, fichier),
    onSuccess: () => client.invalidateQueries({ queryKey: clesControlePrix.pieces(session.locataire(), demandeId) }) });
}

export function useTelechargerPiece(demandeId: string): UseMutationResult<FichierTelecharge, Error, string> {
  const gateway = useControlePrixGateway();
  return useMutation({ mutationFn: (pieceId: string) => gateway.telechargerPiece(demandeId, pieceId) });
}
