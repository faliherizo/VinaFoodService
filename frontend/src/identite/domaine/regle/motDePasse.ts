/** Règles vérifiées par le serveur, dans l'ordre où elles sont annoncées ; la longueur minimale vient de la politique du tenant. */
export const REGLES_MOT_DE_PASSE = ["longueur-minimale", "longueur-maximale", "majuscule", "minuscule", "chiffre", "caractere-special",
  "identifiant"] as const;

/** Code d'erreur rendu par le serveur pour un lien expiré, déjà utilisé, inconnu ou d'un autre tenant (une seule réponse). */
export const CODE_LIEN_INVALIDE = "identite.reinitialisation.lien-invalide";

/** La confirmation reprend-elle exactement le mot de passe saisi ? Vérifiée avant tout envoi. */
export function estConfirmationIdentique(motDePasse: string, confirmation: string): boolean {
  return motDePasse === confirmation;
}

/**
 * Jeton du lien de réinitialisation, porté par le fragment (`#jeton=…`) pour n'atteindre ni le journal du serveur ni l'en-tête
 * `Referer` ; absent ou vide : `null`.
 */
export function jetonDuFragment(fragment: string): string | null {
  const jeton = new URLSearchParams(fragment.replace(/^#/u, "")).get("jeton");
  return jeton === null || jeton === "" ? null : jeton;
}
