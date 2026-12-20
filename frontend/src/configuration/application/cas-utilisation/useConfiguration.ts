import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { ContenuProfil, Session, TableauDeBord } from "../../domaine/modele/Session";
import { clesConfiguration } from "../cle/clesConfiguration";
import { useConfigurationGateway } from "./useConfigurationGateway";

/** Session du tenant ; jamais demandée pour un jeton de plateforme, qui n'a pas de tenant (ADR 0011). */
export function useSessionUtilisateur(): UseQueryResult<Session> {
  const gateway = useConfigurationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesConfiguration.session(session.locataire()), queryFn: () => gateway.lireSession(), staleTime: 60_000,
    enabled: session.portee() === "locataire" });
}

export function useTableauDeBord(): UseQueryResult<TableauDeBord> {
  const gateway = useConfigurationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesConfiguration.tableau(session.locataire()), queryFn: () => gateway.lireTableauDeBord() });
}

/** Composer le tableau de bord relit aussi la session (indicateurs visibles). */
export function useDefinirTableauDeBord(): UseMutationResult<void, Error, readonly string[]> {
  const gateway = useConfigurationGateway();
  const client = useQueryClient();
  const session = useSession();
  return useMutation({ mutationFn: (indicateurs: readonly string[]) => gateway.definirTableauDeBord(indicateurs),
    onSuccess: () => client.invalidateQueries({ queryKey: clesConfiguration.tout(session.locataire()) }) });
}

/** Écriture d'un profil de composition (VF-52) : création sans profil, remplacement sur la version lue sinon. */
export interface EcritureProfil {
  readonly profil: { readonly id: string; readonly version: number } | null;
  readonly contenu: ContenuProfil;
}

/** Créer ou modifier un profil relit le tableau et la session : la composition vue peut changer. */
export function useEnregistrerProfil(): UseMutationResult<void, Error, EcritureProfil> {
  const gateway = useConfigurationGateway();
  const client = useQueryClient();
  const session = useSession();
  return useMutation({
    mutationFn: async ({ profil, contenu }: EcritureProfil) => {
      if (profil === null) {
        await gateway.creerProfil(contenu);
        return;
      }
      await gateway.modifierProfil(profil.id, contenu, profil.version);
    },
    onSuccess: () => client.invalidateQueries({ queryKey: clesConfiguration.tout(session.locataire()) }) });
}

export function useRetirerProfil(): UseMutationResult<void, Error, string> {
  const gateway = useConfigurationGateway();
  const client = useQueryClient();
  const session = useSession();
  return useMutation({ mutationFn: (profil: string) => gateway.retirerProfil(profil),
    onSuccess: () => client.invalidateQueries({ queryKey: clesConfiguration.tout(session.locataire()) }) });
}
