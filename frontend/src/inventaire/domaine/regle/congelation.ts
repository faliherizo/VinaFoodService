/** Période ISO 8601 en années, mois, semaines et jours (« P3M », « P14D », « P1Y6M », « P2W ») ; l'heure n'en fait pas partie. */
const PERIODE = /^P(?:(\d+)Y)?(?:(\d+)M)?(?:(\d+)W)?(?:(\d+)D)?$/;
const JOUR = /^(\d{4})-(\d{2})-(\d{2})$/;
const MOIS_MAXIMUM = 24;

interface Periode {
  readonly annees: number;
  readonly mois: number;
  readonly jours: number;
}

function periode(code: string): Periode | null {
  const morceaux = PERIODE.exec(code);
  if (morceaux === null || code === "P") return null;
  const [, annees = "0", mois = "0", semaines = "0", jours = "0"] = morceaux;
  return { annees: Number(annees), mois: Number(mois), jours: Number(semaines) * 7 + Number(jours) };
}

function enTexte(date: Date): string {
  return date.toISOString().slice(0, 10);
}

/** Dernier jour du mois (mois de 0 à 11, éventuellement au-delà de 11). */
function dernierJour(annee: number, mois: number): number {
  return new Date(Date.UTC(annee, mois + 1, 0)).getUTCDate();
}

/**
 * Date limite d'utilisation que calculera le serveur (ADR 0133) : le jour de congélation plus la durée, mois ajoutés d'abord en
 * ramenant au dernier jour du mois au besoin (31 janvier + 1 mois = 28 février), puis les jours. `null` : jour ou durée illisible,
 * nulle ou au-delà de 24 mois ; l'aperçu ne s'affiche pas et le serveur tranche.
 */
export function dateLimite(congeleLe: string, codeDuree: string): string | null {
  const jour = JOUR.exec(congeleLe);
  const duree = periode(codeDuree);
  if (jour === null || duree === null) return null;
  const mois = duree.annees * 12 + duree.mois;
  const [, annee = "0", moisDuJour = "1", quantieme = "1"] = jour;
  const depart = Date.UTC(Number(annee), Number(moisDuJour) - 1, Number(quantieme));
  const limiteMois = new Date(Date.UTC(Number(annee), Number(moisDuJour) - 1 + mois, 1));
  const borne = new Date(Date.UTC(Number(annee), Number(moisDuJour) - 1 + MOIS_MAXIMUM, Number(quantieme)));
  const quantiemeLimite = Math.min(Number(quantieme), dernierJour(limiteMois.getUTCFullYear(), limiteMois.getUTCMonth()));
  const limite = new Date(Date.UTC(limiteMois.getUTCFullYear(), limiteMois.getUTCMonth(), quantiemeLimite + duree.jours));
  if (limite.getTime() <= depart || limite.getTime() > borne.getTime()) return null;
  return enTexte(limite);
}

/** Codes de durée que le serveur accepte : ceux dont il peut calculer la limite. */
export function estDureeLisible(code: string): boolean {
  return dateLimite("2000-01-01", code) !== null;
}

/** Jour civil local (« AAAA-MM-JJ ») d'un instant : le jour de congélation proposé par défaut. */
export function jourLocal(instant: Date): string {
  const mois = String(instant.getMonth() + 1).padStart(2, "0");
  const jour = String(instant.getDate()).padStart(2, "0");
  return `${String(instant.getFullYear())}-${mois}-${jour}`;
}
