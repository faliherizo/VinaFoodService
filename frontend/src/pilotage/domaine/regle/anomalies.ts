import type { Anomalie, DecisionAnomalie, EcranAnomalie, EtatAnomalie, FiltresAnomalies, TypeAnomalie } from "../modele/Anomalie";

/** Types connus du client, dans l'ordre du catalogue. */
export const TYPES_ANOMALIE: readonly TypeAnomalie[] = ["CORRECTIONS_REPETEES", "ECART_HORS_NORME", "SAISIE_INCOHERENTE", "MODIFICATION_TARDIVE",
  "SERVI_SUPERIEUR_PRODUIT", "PERTE_SUPERIEURE_STOCK", "RECEPTION_SUPERIEURE_COMMANDE", "PRIX_RECU_HORS_INTERVALLE", "MODIFICATION_APRES_CLOTURE"];
export const ETATS_ANOMALIE: readonly EtatAnomalie[] = ["A_EXAMINER", "PRISE_EN_CHARGE", "JUSTIFIEE", "EXCLUE"];
export const DECISIONS_ANOMALIE: readonly DecisionAnomalie[] = ["PRISE_EN_CHARGE", "JUSTIFIEE", "EXCLUE"];
export const ECRANS_ANOMALIE: readonly EcranAnomalie[] = ["PRESENCES", "PRODUCTION", "INVENTAIRE", "PERTES", "RECEPTIONS"];

/** Anomalies par page de la liste. */
export const ANOMALIES_PAR_PAGE = 20;
/** Longueur maximale du motif (borne du serveur). */
export const MOTIF_MAX = 500;

const JOUR_CIVIL = /^\d{4}-\d{2}-\d{2}$/;

function parmi<T extends string>(valeurs: readonly T[], lue: string | null): T | "" {
  return valeurs.find((valeur) => valeur === lue) ?? "";
}

export function estTypeAnomalie(valeur: string): valeur is TypeAnomalie {
  return TYPES_ANOMALIE.some((type) => type === valeur);
}

/** Filtres et page lus dans l'adresse ; une valeur inconnue est ignorée. */
export function filtresAnomalies(lire: (nom: string) => string | null): { filtres: FiltresAnomalies; page: number } {
  const depuis = lire("depuis") ?? "";
  return { filtres: { siteId: lire("site") ?? "", type: parmi(TYPES_ANOMALIE, lire("type")), etat: parmi(ETATS_ANOMALIE, lire("etat")),
    depuis: JOUR_CIVIL.test(depuis) ? depuis : "" }, page: Math.max(1, Number(lire("page") ?? "1") || 1) };
}

/** Paramètres d'adresse des filtres (vides omis) et de la page (omise à la première). */
export function versAdresseAnomalies(filtres: FiltresAnomalies, page: number): Record<string, string> {
  const valeurs: Record<string, string> = { site: filtres.siteId, type: filtres.type, etat: filtres.etat, depuis: filtres.depuis,
    page: page > 1 ? String(page) : "" };
  return Object.fromEntries(Object.entries(valeurs).filter(([, valeur]) => valeur !== ""));
}

const ECRANS: Readonly<Record<EcranAnomalie, (site: string, jour: string) => string>> = {
  PRESENCES: () => "/planification/previsions",
  PRODUCTION: (site, jour) => `/site/journee?siteId=${site}&jour=${jour}`,
  INVENTAIRE: (site) => `/site/inventaire?site=${site}`,
  PERTES: (site) => `/site/inventaire?site=${site}`,
  RECEPTIONS: () => "/approvisionnement/receptions",
};

/** Écran où corriger la donnée d'une anomalie, à son site et à son jour. */
export function cheminCorrection(anomalie: Anomalie): string {
  return ECRANS[anomalie.ecran](encodeURIComponent(anomalie.siteId), encodeURIComponent(anomalie.jour));
}

/** Historique de la donnée au journal des saisies. */
export function cheminHistorique(anomalie: Anomalie): string {
  return `/administration/saisies?${new URLSearchParams({ objet: anomalie.cleObjet }).toString()}`;
}

/** Une anomalie à examiner ou prise en charge reste ouverte ; justifiée ou exclue, elle sort de la liste par défaut. */
export function estOuverte(anomalie: Anomalie): boolean {
  return anomalie.etat === "A_EXAMINER" || anomalie.etat === "PRISE_EN_CHARGE";
}

/** Justifier ou exclure clôt l'examen : un motif est exigé. */
export function exigeMotif(decision: DecisionAnomalie): boolean {
  return decision !== "PRISE_EN_CHARGE";
}

const INSTANT = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2}(\.\d+)?)?Z$/;

/** Forme d'une valeur de facteur d'anomalie : instant, date civile, nombre, booléen, ou texte tel quel. */
export function formeFacteur(valeur: string): "instant" | "date" | "nombre" | "booleen" | "texte" {
  if (INSTANT.test(valeur)) return "instant";
  if (JOUR_CIVIL.test(valeur)) return "date";
  if (valeur === "true" || valeur === "false") return "booleen";
  return valeur.trim() !== "" && Number.isFinite(Number(valeur)) ? "nombre" : "texte";
}
