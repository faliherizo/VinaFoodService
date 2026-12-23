/** Catégories de conservation proposées au filtre de l'archive (MT-08 b et c), dans l'ordre du serveur. */
export const CATEGORIES_RETENTION: readonly string[] = ["EVENEMENTS_SECURITE", "NOTIFICATIONS", "CONSULTATIONS_SENSIBLES",
  "JOURNAL_ACCES", "AVIS_ALERTES", "JOURNAL_SAISIES"];

/** Contenu archivé indenté pour la lecture ; un texte qui n'est pas du JSON est rendu tel quel. */
export function contenuLisible(contenu: string): string {
  try {
    return JSON.stringify(JSON.parse(contenu), null, 2);
  } catch {
    return contenu;
  }
}
