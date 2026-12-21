import type { CriteresSaisies } from "../modele/Saisies";

/** Natures de saisie tracées connues du client (présences réelles, production d'un repas, compte d'inventaire, annulation d'un transfert). */
export const NATURES_SAISIE = ["prevision.presence-reelle", "production.repas", "inventaire.compte", "finance.transfert-annule"] as const;

/** Traces par page du journal des saisies. */
export const SAISIES_PAR_PAGE = 20;

const JOUR_CIVIL = /^\d{4}-\d{2}-\d{2}$/;

/** Clé de libellé d'une nature : les points du code deviendraient des niveaux de traduction. */
export function cleNature(nature: string): string {
  return nature.replaceAll(".", "_");
}

/** Critères et page lus dans l'adresse ; une nature inconnue ou une date mal formée est ignorée. */
export function criteresSaisies(lire: (nom: string) => string | null): { criteres: CriteresSaisies; page: number } {
  const nature = lire("nature") ?? "";
  const jour = (nom: string) => { const valeur = lire(nom) ?? ""; return JOUR_CIVIL.test(valeur) ? valeur : ""; };
  return { criteres: { nature: NATURES_SAISIE.some((connue) => connue === nature) ? nature : "", objet: (lire("objet") ?? "").trim(),
    debut: jour("debut"), fin: jour("fin") }, page: Math.max(1, Number(lire("page") ?? "1") || 1) };
}

/** Paramètres d'adresse des critères (vides omis) et de la page (omise à la première). */
export function versAdresseSaisies(criteres: CriteresSaisies, page: number): Record<string, string> {
  const valeurs: Record<string, string> = { ...criteres, page: page > 1 ? String(page) : "" };
  return Object.fromEntries(Object.entries(valeurs).filter(([, valeur]) => valeur !== ""));
}
