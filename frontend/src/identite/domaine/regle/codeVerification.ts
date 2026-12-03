/**
 * Code de vérification tel que saisi ou collé (WCAG 3.3.8 : le collage n'est jamais bloqué) : les espaces qu'une application
 * d'authentification insère pour la lisibilité (« 123 456 ») sont retirés ; le serveur juge seul de la forme.
 */
export function codeSaisi(texte: string): string {
  return texte.replace(/\s/gu, "");
}
