import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { PageListe } from "../../domaine/modele/Annuaire";
import type { EtatJetonScim, GroupeProvisionne, JetonScimEmis, ProtectionAdministration } from "../../domaine/modele/Federation";
import { clesIdentite } from "../cle/clesIdentite";
import { useFederationGateway } from "./useFederationGateway";

/** Relecture d'une clé du tenant après une écriture. */
function useRelecture(cle: (locataire: string) => readonly string[]): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: cle(session.locataire()) });
}

export function useJetonScim(): UseQueryResult<EtatJetonScim> {
  const gateway = useFederationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.jetonScim(session.locataire()), queryFn: () => gateway.lireJetonScim() });
}

/** Le jeton émis n'est jamais mis en cache : seul son état est relu. */
export function useEmettreJetonScim(): UseMutationResult<JetonScimEmis, Error, void> {
  const gateway = useFederationGateway();
  return useMutation({ mutationFn: () => gateway.emettreJetonScim(), onSuccess: useRelecture(clesIdentite.jetonScim) });
}

export function useRevoquerJetonScim(): UseMutationResult<void, Error, void> {
  const gateway = useFederationGateway();
  return useMutation({ mutationFn: () => gateway.revoquerJetonScim(), onSuccess: useRelecture(clesIdentite.jetonScim) });
}

export function useGroupesProvisionnes(page: number): UseQueryResult<PageListe<GroupeProvisionne>> {
  const gateway = useFederationGateway();
  const session = useSession();
  return useQuery({ queryKey: [...clesIdentite.groupesProvisionnes(session.locataire()), "page", page],
    queryFn: () => gateway.listerGroupes(page) });
}

/** Rôles liés à un groupe provisionné. */
export interface LiaisonRoles {
  readonly groupe: string;
  readonly roleIds: readonly string[];
}

export function useLierRolesGroupe(): UseMutationResult<void, Error, LiaisonRoles> {
  const gateway = useFederationGateway();
  return useMutation({ mutationFn: ({ groupe, roleIds }: LiaisonRoles) => gateway.lierRoles(groupe, roleIds),
    onSuccess: useRelecture(clesIdentite.groupesProvisionnes) });
}

export function useProtectionAdministration(): UseQueryResult<ProtectionAdministration> {
  const gateway = useFederationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.protectionAdministration(session.locataire()), queryFn: () => gateway.lireProtection() });
}

/** Exiger le second facteur ne retire rien à la session qui l'exige : le serveur refuse si elle n'en porte pas la preuve (422). */
export function useDefinirProtectionAdministration(): UseMutationResult<void, Error, ProtectionAdministration> {
  const gateway = useFederationGateway();
  return useMutation({ mutationFn: (protection: ProtectionAdministration) => gateway.definirProtection(protection),
    onSuccess: useRelecture(clesIdentite.protectionAdministration) });
}
