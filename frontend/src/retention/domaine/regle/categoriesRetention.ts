/** Catégories de conservation proposées au filtre de l'archive (MT-08 b et c), dans l'ordre du serveur. */
export const CATEGORIES_RETENTION: readonly string[] = ["TRACES_MESSAGES", "QUARANTAINE_MESSAGES", "NOTIFICATIONS",
  "CONSULTATIONS_SENSIBLES", "JOURNAL_ACCES", "SEJOURS_CLOS", "INTERVENTIONS"];

/** Contenu archivé indenté pour la lecture ; un texte qui n'est pas du JSON est rendu tel quel. */
export function contenuLisible(contenu: string): string {
  try {
    return JSON.stringify(JSON.parse(contenu), null, 2);
  } catch {
    return contenu;
  }
}
