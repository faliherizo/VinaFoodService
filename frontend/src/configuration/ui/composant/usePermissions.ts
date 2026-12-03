import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import { useSessionUtilisateur } from "../../application/cas-utilisation/useConfiguration";

/**
 * Permissions effectives de l'utilisateur pour composer les menus (MT-06 a, règle 2). Pendant le chargement ou en cas d'échec :
 * `null`, et seul le tableau de bord reste proposé (le serveur refuse de toute façon ce qui n'est pas permis). Un opérateur de la
 * plateforme a celles de son jeton (MT-01 bis, règle 1).
 */
export function usePermissions(): ReadonlySet<string> | null {
  const session = useSession();
  const utilisateur = useSessionUtilisateur();
  if (session.portee() === "plateforme") return new Set(session.permissionsPlateforme());
  return utilisateur.data === undefined ? null : new Set(utilisateur.data.permissions);
}
