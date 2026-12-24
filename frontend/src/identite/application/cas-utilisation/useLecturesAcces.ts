import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  Attribution, IdentiteExterne, InstallationPortee, OrganisationRattachable, PageUtilisateurs, ParametresSession, RattachementUtilisateur, Role,
} from "../../domaine/modele/Acces";
import { clesIdentite } from "../cle/clesIdentite";
import { useAccesGateway } from "./useAccesGateway";

export function usePermissions(): UseQueryResult<readonly string[]> {
  const gateway = useAccesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.permissions(session.locataire()), queryFn: () => gateway.listerPermissions() });
}

export function useRoles(): UseQueryResult<readonly Role[]> {
  const gateway = useAccesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.roles(session.locataire()), queryFn: () => gateway.listerRoles() });
}

export function useUtilisateurs(page: number): UseQueryResult<PageUtilisateurs> {
  const gateway = useAccesGateway();
  const session = useSession();
  return useQuery({ queryKey: [...clesIdentite.utilisateurs(session.locataire()), "page", page],
    queryFn: () => gateway.listerUtilisateurs(page) });
}

export function useAttributions(utilisateur: string): UseQueryResult<readonly Attribution[]> {
  const gateway = useAccesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.attributions(session.locataire(), utilisateur),
    queryFn: () => gateway.listerAttributions(utilisateur) });
}

export function useInstallationsPortee(): UseQueryResult<readonly InstallationPortee[]> {
  const gateway = useAccesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.installations(session.locataire()), queryFn: () => gateway.listerInstallations() });
}

export function useIdentitesExternes(utilisateur: string): UseQueryResult<readonly IdentiteExterne[]> {
  const gateway = useAccesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.identites(session.locataire(), utilisateur), queryFn: () => gateway.listerIdentites(utilisateur) });
}

export function useParametresSessionAdministres(): UseQueryResult<ParametresSession> {
  const gateway = useAccesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.sessionTenant(session.locataire()), queryFn: () => gateway.lireParametresSession() });
}

export function useOrganisationsRattachables(): UseQueryResult<readonly OrganisationRattachable[]> {
  const gateway = useAccesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.organisationsRattachables(session.locataire()), queryFn: () => gateway.listerOrganisations() });
}

/** Rattachement en vigueur (aucun : aucun accès) et historique daté (ADR 0201). */
export function useOrganisationUtilisateur(utilisateur: string): UseQueryResult<RattachementUtilisateur> {
  const gateway = useAccesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIdentite.organisationUtilisateur(session.locataire(), utilisateur),
    queryFn: () => gateway.lireOrganisation(utilisateur) });
}
