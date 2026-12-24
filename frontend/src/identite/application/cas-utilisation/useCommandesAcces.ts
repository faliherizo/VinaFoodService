import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  CibleRattachement, Invitation, NouveauRole, NouvelleAttribution, NouvelUtilisateur, SaisieParametresSession,
} from "../../domaine/modele/Acces";
import { clesIdentite } from "../cle/clesIdentite";
import { useAccesGateway } from "./useAccesGateway";

/** Toute commande d'accès invalide les accès du tenant (rôles, utilisateurs, attributions). */
function useInvalidation(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesIdentite.tout(session.locataire()) });
}

export function useCreerRole(): UseMutationResult<string, Error, NouveauRole> {
  const gateway = useAccesGateway();
  return useMutation({ mutationFn: (nouveau: NouveauRole) => gateway.creerRole(nouveau), onSuccess: useInvalidation() });
}

export function useInscrireUtilisateur(): UseMutationResult<string, Error, NouvelUtilisateur> {
  const gateway = useAccesGateway();
  return useMutation({ mutationFn: (nouvel: NouvelUtilisateur) => gateway.inscrireUtilisateur(nouvel), onSuccess: useInvalidation() });
}

export function useChangerEtat(): UseMutationResult<void, Error, { readonly utilisateur: string; readonly actif: boolean }> {
  const gateway = useAccesGateway();
  return useMutation({ mutationFn: ({ utilisateur, actif }) => gateway.changerEtat(utilisateur, actif), onSuccess: useInvalidation() });
}

export function useAttribuer(utilisateur: string): UseMutationResult<string, Error, NouvelleAttribution> {
  const gateway = useAccesGateway();
  return useMutation({ mutationFn: (nouvelle: NouvelleAttribution) => gateway.attribuer(utilisateur, nouvelle),
    onSuccess: useInvalidation() });
}

export function useRetirerAttribution(utilisateur: string): UseMutationResult<void, Error, string> {
  const gateway = useAccesGateway();
  return useMutation({ mutationFn: (attribution: string) => gateway.retirerAttribution(utilisateur, attribution),
    onSuccess: useInvalidation() });
}

export function useRattacherIdentite(utilisateur: string): UseMutationResult<string, Error, string> {
  const gateway = useAccesGateway();
  return useMutation({ mutationFn: (sujetExterne: string) => gateway.rattacherIdentite(utilisateur, sujetExterne),
    onSuccess: useInvalidation() });
}

export function useDetacherIdentite(utilisateur: string): UseMutationResult<void, Error, string> {
  const gateway = useAccesGateway();
  return useMutation({ mutationFn: (identite: string) => gateway.detacherIdentite(utilisateur, identite), onSuccess: useInvalidation() });
}

/** Le code rendu n'est conservé que par la mutation : jamais en cache ni dans l'URL. */
export function useInviter(utilisateur: string): UseMutationResult<Invitation, Error, void> {
  const gateway = useAccesGateway();
  return useMutation({ mutationFn: () => gateway.inviter(utilisateur) });
}

/** Définit les paramètres de session du tenant ; les sessions ouvertes les appliquent à la relecture suivante. */
export function useDefinirParametresSession(): UseMutationResult<void, Error, SaisieParametresSession> {
  const gateway = useAccesGateway();
  return useMutation({ mutationFn: (saisie: SaisieParametresSession) => gateway.definirParametresSession(saisie),
    onSuccess: useInvalidation() });
}

/** Rattache l'utilisateur au donneur d'ordre ou à l'organisation partenaire choisie, à compter d'aujourd'hui (ADR 0201). */
export function useChoisirOrganisation(utilisateur: string): UseMutationResult<void, Error, CibleRattachement> {
  const gateway = useAccesGateway();
  return useMutation({ mutationFn: (cible: CibleRattachement) => gateway.definirOrganisation(utilisateur, cible),
    onSuccess: useInvalidation() });
}

/** Met fin au rattachement aujourd'hui : l'utilisateur n'a plus aucun accès (ADR 0201). */
export function useMettreFinAuRattachement(utilisateur: string): UseMutationResult<void, Error, void> {
  const gateway = useAccesGateway();
  return useMutation({ mutationFn: () => gateway.retirerOrganisation(utilisateur), onSuccess: useInvalidation() });
}
