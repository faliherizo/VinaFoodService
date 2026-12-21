import type { ChoixCanalAvis, LangueAvis, PlafondCourriels } from "../modele/Alerte";

/** Langues du résumé par courriel, dans l'ordre proposé. */
export const LANGUES_AVIS: readonly LangueAvis[] = ["fr-CA", "en-CA"];

/** Code d'erreur de l'API quand le consentement n'est pas coché : même message côté client. */
export const CONSENTEMENT_REQUIS = "pilotage.avis.courriel.consentement-requis";
export const PLAFOND_HORS_BORNES = "pilotage.avis.courriel.plafond-hors-bornes";

/** Langue de l'interface si la plateforme la parle pour le courriel ; sinon fr-CA. */
export function langueAvis(langue: string): LangueAvis {
  return LANGUES_AVIS.find((connue) => connue === langue) ?? "fr-CA";
}

/** Le choix est-il transmissible ? Le courriel sans consentement coché ne l'est pas (code de l'erreur), le retrait toujours. */
export function erreurChoix(choix: ChoixCanalAvis): string | null {
  return choix.courriel && !choix.consentement ? CONSENTEMENT_REQUIS : null;
}

/** Plafond saisi : un entier dans les bornes, sinon le code de l'erreur. */
export function plafondSaisi(texte: string, bornes: PlafondCourriels): number | string {
  const valeur = Number(texte.trim());
  return texte.trim() !== "" && Number.isInteger(valeur) && valeur >= bornes.minimum && valeur <= bornes.maximum
    ? valeur : PLAFOND_HORS_BORNES;
}
