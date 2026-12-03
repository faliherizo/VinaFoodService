import type { ModeConnexion, ModesConnexion } from "../modele/SecondFacteur";

/** Modes tant que l'organisation n'est pas connue (ou en cas de lecture impossible) : la locale seule, comme le serveur (CA-1). */
export const MODES_PAR_DEFAUT: ModesConnexion = { locale: true, annuaire: false };

/** Mode du formulaire : le seul proposé, sinon celui que la personne a choisi, la locale à défaut. */
export function modeRetenu(modes: ModesConnexion, choix: ModeConnexion | null): ModeConnexion {
  if (!modes.annuaire) return "locale";
  if (!modes.locale) return "annuaire";
  return choix ?? "locale";
}

/** Le choix du mode n'est proposé que si l'organisation offre les deux. */
export function estChoixPropose(modes: ModesConnexion): boolean {
  return modes.locale && modes.annuaire;
}
