import { ErreurApi, type ErreurDeChamp } from "../../../commun/domaine/erreur/ErreursApi";

/** Champ de base d'un chemin d'erreur (« ingredients[2].quantite » → « ingredients ») : une liste s'annonce dans son groupe. */
export function champDeBase(chemin: string): string {
  return chemin.replace(/[.[].*$/, "");
}

/** Codes d'erreur d'un groupe de champs (une liste et ses lignes), sans doublon, dans l'ordre reçu. */
export function codesDuGroupe(erreur: unknown, champ: string): readonly string[] {
  if (!(erreur instanceof ErreurApi)) return [];
  return [...new Set(erreur.erreurs.filter((candidate) => champDeBase(candidate.champ) === champ).map((candidate) => candidate.code))];
}

/** Erreurs de champ d'un refus de saisie (400) ; tout autre refus n'en a pas. */
export function erreursDeChamp(erreur: unknown): readonly ErreurDeChamp[] {
  return erreur instanceof ErreurApi ? erreur.erreurs : [];
}
