/**
 * Fuseau de la plateforme (`vinafood.fuseau-horaire` de l'API) : « aujourd'hui » se juge dans ce fuseau, pas dans celui du conteneur de
 * test (UTC). Sinon, le soir à Montréal, une date du jour calculée en UTC paraît future à l'API.
 */
const FUSEAU_PLATEFORME = process.env["VINAFOOD_E2E_FUSEAU"] ?? "America/Toronto";
const JOUR = new Intl.DateTimeFormat("en-CA", { timeZone: FUSEAU_PLATEFORME, year: "numeric", month: "2-digit", day: "2-digit" });

/** Date AAAA-MM-JJ dans le fuseau de la plateforme, tant de jours avant aujourd'hui (une date de début n'est jamais future). */
export function joursAvant(jours: number): string {
  return JOUR.format(new Date(Date.now() - jours * 24 * 3600 * 1000));
}

/** Libellé « code — libellé » des listes de valeurs de catalogue. */
export const libelleValeur = (valeur: { readonly code: string; readonly libelle: string }) => `${valeur.code} — ${valeur.libelle}`;
