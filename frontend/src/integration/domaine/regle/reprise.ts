import { TAILLE_MAXIMALE_FICHIER, type EtatLot, type TypeReprise } from "../modele/Reprise";

/** Type dont les lignes reprises peuvent être activées dès l'application (sinon, elles restent en brouillon). */
export const TYPE_ACTIVABLE = "recettes";

/** Numéro lisible d'un lot : « L-0012 ». */
export function numeroLot(numero: number): string {
  return `L-${String(numero).padStart(4, "0")}`;
}

/**
 * Action offerte sur un lot : l'appliquer tant qu'il ne l'a jamais été et qu'une ligne est reprise, le rejouer sinon. Un lot
 * rejeté se rejoue : ses lignes sont recontrôlées, celles qui sont devenues valides (référentiel complété) s'appliquent.
 */
export function actionDuLot(etat: EtatLot): "appliquer" | "rejouer" {
  return etat === "VALIDE" || etat === "VALIDE_AVEC_ERREURS" ? "appliquer" : "rejouer";
}

export function estTropVolumineux(fichier: Blob): boolean {
  return fichier.size > TAILLE_MAXIMALE_FICHIER;
}

export function proposeActivation(type: string): boolean {
  return type === TYPE_ACTIVABLE;
}

/** Le type choisi se date-t-il (VF-64) ? Le serveur le publie ; aucun type n'est nommé ici. */
export function proposeDateOuverture(types: readonly TypeReprise[], type: string): boolean {
  return types.some((publie) => publie.type === type && publie.accepteDateOuverture);
}

/** Jour d'un instant ISO dans la langue de l'interface (fr-CA et en-CA : AAAA-MM-JJ) ; l'instant illisible est rendu tel quel. */
export function jourDe(instant: string, langue: string): string {
  const date = new Date(instant);
  return Number.isNaN(date.getTime()) ? instant : new Intl.DateTimeFormat(langue, { dateStyle: "short" }).format(date);
}
