import type { Recette } from "../modele/Recette";

/** Bornes de la mise à l'échelle (CA-14) : le serveur les vérifie aussi. */
export const PORTIONS_MINIMUM = 1;
export const PORTIONS_MAXIMUM = 100_000;

/**
 * Version à afficher : celle demandée (`?version=n`) si la recette la compte, sinon l'active, sinon le brouillon, sinon la plus
 * récente ; `null` si la recette n'a aucune version.
 */
export function numeroAffiche(recette: Recette, demande: string | null): number | null {
  const numero = Number(demande);
  if (demande !== null && recette.versions.some((version) => version.numero === numero)) return numero;
  return recette.versionActive ?? recette.versionBrouillon ?? recette.versions.at(-1)?.numero ?? null;
}

/** « Nouvelle version » : il faut une version active à copier, et aucun brouillon déjà ouvert (CA-5). */
export function peutOuvrirVersion(recette: Recette): boolean {
  return recette.versionActive !== null && recette.versionBrouillon === null;
}

/** Permissions de l'utilisateur sur le bottin (CA-16) ; le serveur refuse de toute façon ce qui n'est pas permis. */
export interface Droits {
  readonly peutEcrire: boolean;
  readonly peutProposer: boolean;
  readonly peutApprouver: boolean;
}

export interface Commandes {
  readonly nouvelleVersion: boolean;
  readonly modifierBrouillon: boolean;
  readonly activerBrouillon: boolean;
  readonly modifierFiche: boolean;
}

/** Commandes proposées sur la fiche : selon les permissions et l'état des versions (un brouillon ouvert, une version active). */
export function commandesPermises(recette: Recette, droits: Droits): Commandes {
  const aUnBrouillon = recette.versionBrouillon !== null;
  return { nouvelleVersion: droits.peutProposer && peutOuvrirVersion(recette), modifierBrouillon: droits.peutProposer && aUnBrouillon,
    activerBrouillon: droits.peutApprouver && aUnBrouillon, modifierFiche: droits.peutEcrire };
}

/** Portions à produire saisies : entier de 1 à 100 000, sinon `null` (aucune requête n'est envoyée). */
export function lirePortions(saisie: string): number | null {
  const texte = saisie.trim();
  if (!/^\d{1,6}$/.test(texte)) return null;
  const portions = Number(texte);
  return portions >= PORTIONS_MINIMUM && portions <= PORTIONS_MAXIMUM ? portions : null;
}

function deuxChiffres(valeur: number): string {
  return String(valeur).padStart(2, "0");
}

/** Date locale d'un instant ISO 8601, au format AAAA-MM-JJ comme le reste de l'application ; un instant illisible est rendu tel quel. */
export function dateDeLInstant(instant: string): string {
  const date = new Date(instant);
  if (Number.isNaN(date.getTime())) return instant;
  return `${String(date.getFullYear())}-${deuxChiffres(date.getMonth() + 1)}-${deuxChiffres(date.getDate())}`;
}
