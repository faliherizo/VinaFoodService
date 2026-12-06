import { MOIS_EXERCICE, type ReferencesBudgets } from "../modele/Budgets";

/** Sens d'un écart au budget : il s'écrit (« +4,3 % », « −2,1 % »), jamais par la seule couleur. */
export type SensEcart = "hausse" | "baisse" | "nul" | "aucun";

export function sensEcart(ecart: number | null): SensEcart {
  if (ecart === null) return "aucun";
  if (ecart > 0) return "hausse";
  return ecart < 0 ? "baisse" : "nul";
}

/** Montant annuel réparti en douze mois égaux au cent ; le dernier mois prend le reste. Vide ou invalide : rien n'est proposé. */
export function repartir(annuel: string): readonly string[] | null {
  const valeur = Number(annuel.trim().replace(",", "."));
  if (annuel.trim() === "" || !Number.isFinite(valeur) || valeur < 0) return null;
  const cents = Math.round(valeur * 100);
  const parMois = Math.floor(cents / MOIS_EXERCICE);
  const reste = cents - parMois * (MOIS_EXERCICE - 1);
  return Array.from({ length: MOIS_EXERCICE }, (_, rang) => ((rang === MOIS_EXERCICE - 1 ? reste : parMois) / 100).toFixed(2));
}

/** Somme des montants saisis ; `null` dès qu'un montant est vide ou illisible. */
export function sommeSaisie(montants: readonly string[]): number | null {
  const valeurs = montants.map((montant) => (montant.trim() === "" ? Number.NaN : Number(montant.trim().replace(",", "."))));
  if (valeurs.some((valeur) => !Number.isFinite(valeur))) return null;
  return Math.round(valeurs.reduce((total, valeur) => total + valeur, 0) * 100) / 100;
}

/** Part d'un montant dans un total, en pourcentage ; un total nul ou négatif donne 0. */
export function partDu(montant: number, total: number): number {
  return total > 0 ? (montant / total) * 100 : 0;
}

/** Plus grande valeur d'une série, pour l'échelle d'un graphique ; jamais nulle. */
export function maximum(valeurs: readonly number[]): number {
  return Math.max(1, ...valeurs);
}

/** Cellule texte qui commencerait par un caractère de formule : préfixée d'une apostrophe (injection CSV, OWASP). */
function neutraliser(cellule: string): string {
  return /^[=+\-@\t\r]/.test(cellule) ? `'${cellule}` : cellule;
}

function cellule(valeur: string | number): string {
  const texte = typeof valeur === "number" ? String(valeur) : neutraliser(valeur);
  return /[",\n\r;]/.test(texte) ? `"${texte.replaceAll("\"", "\"\"")}"` : texte;
}

/** Fichier CSV (RFC 4180, séparateur virgule, fin de ligne CRLF) : nombres tels quels, textes protégés. */
export function versCsv(lignes: readonly (readonly (string | number)[])[]): string {
  return lignes.map((ligne) => ligne.map(cellule).join(",")).join("\r\n");
}

/** Fraîcheur affichée : jour des données comptables et, si l'échange suivant a échoué, jour de cet échec. */
export interface FraicheurAffichee {
  readonly jour: string | null;
  readonly echec: string | null;
}

/**
 * Jour des données comptables (VF-27, maquette 18) : celui du dernier chargement réussi du connecteur financier actif, sinon celui
 * de la dernière écriture du journal ; l'échec n'est rapporté que si l'échange suivant a échoué. Les instants sont lus en UTC.
 */
export function fraicheurComptable(references: ReferencesBudgets): FraicheurAffichee {
  const { connecteurActif, dernierChargement, dernierEchec, enRetard } = references.donneesComptables;
  const charge = connecteurActif ? dernierChargement : null;
  return { jour: charge === null ? references.derniereEcriture : charge.slice(0, 10),
    echec: connecteurActif && enRetard && dernierEchec !== null ? dernierEchec.slice(0, 10) : null };
}
