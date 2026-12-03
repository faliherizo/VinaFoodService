/** Écrans publics de la connexion locale (VM-02, CA-9). */
export const CHEMIN_CONNEXION = "/connexion";
export const CHEMIN_MOT_DE_PASSE_OUBLIE = "/connexion/mot-de-passe-oublie";

/** Chemin d'un écran de connexion qui conserve l'organisation déjà connue, pour ne pas la faire ressaisir. */
export function cheminAvecOrganisation(chemin: string, organisation: string | null): string {
  return organisation === null || organisation === "" ? chemin : `${chemin}?${new URLSearchParams({ organisation }).toString()}`;
}
