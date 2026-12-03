const CONNEXION = "/connexion";
// eslint-disable-next-line no-control-regex -- la règle vise précisément les caractères de contrôle (écart E-16)
const CONTROLE = /[\u0000-\u001f\u007f]/u;

/** Page de connexion, avec la page à retrouver après connexion et le motif de la fermeture, s'il y en a un. */
export function cheminConnexion(retour: string, motif: string | null): string {
  const parametres = new URLSearchParams({ retour });
  if (motif !== null) parametres.set("motif", motif);
  return `${CONNEXION}?${parametres.toString()}`;
}

/**
 * Page où revenir après connexion : un chemin interne seulement (« / » suivi d'autre chose qu'une barre oblique ou une barre
 * inverse), sans caractère de contrôle, jamais la connexion elle-même ; sinon l'accueil. Empêche une redirection ouverte vers un autre
 * site : un navigateur ignore la tabulation ou le saut de ligne d'une URL, « /\t/ailleurs » deviendrait « //ailleurs » (écart E-16).
 */
export function retourApresConnexion(retour: string | null): string {
  if (retour === null || CONTROLE.test(retour) || !/^\/(?![/\\])/.test(retour) || retour.startsWith(CONNEXION)) return "/";
  return retour;
}
