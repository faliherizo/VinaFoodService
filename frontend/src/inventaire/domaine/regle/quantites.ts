/**
 * Nombre saisi → nombre : la virgule décimale du français et les espaces sont admis ; vide ou illisible donne `null`, que le serveur
 * refuse sur le champ (le client ne double pas sa validation).
 */
export function nombreSaisi(saisie: string): number | null {
  const texte = saisie.trim().replace(/\s/g, "").replace(",", ".").replace("−", "-");
  if (texte === "") return null;
  const valeur = Number(texte);
  return Number.isFinite(valeur) ? valeur : null;
}

/** Saisie après un appui sur « − » ou « + » : un pas d'une unité, jamais sous zéro ; une saisie illisible repart de zéro. */
export function quantiteApresPas(saisie: string, pas: number, langue: string): string {
  const courante = nombreSaisi(saisie) ?? 0;
  const suivante = Math.max(0, Math.round((courante + pas) * 1000) / 1000);
  return new Intl.NumberFormat(langue, { maximumFractionDigits: 3, useGrouping: false }).format(suivante);
}

/** Quantité affichée dans la langue, au plus 3 décimales ; `signee` : signe toujours écrit, sauf pour zéro (« +2 », « −1,5 »). */
export function formaterQuantite(valeur: number, langue: string, signee = false): string {
  return new Intl.NumberFormat(langue, { maximumFractionDigits: 3, signDisplay: signee ? "exceptZero" : "auto" }).format(valeur);
}

/** Pourcentage signé à une décimale (« −85,0 % ») ; `null` : sans pourcentage (théorique nul). */
export function formaterPourcentage(valeur: number | null, langue: string): string | null {
  if (valeur === null) return null;
  return new Intl.NumberFormat(langue, { style: "percent", minimumFractionDigits: 1, maximumFractionDigits: 1, signDisplay: "exceptZero" })
    .format(valeur / 100);
}

/** Instant ISO 8601 affiché selon la langue (date et heure courtes). */
export function formaterInstant(iso: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));
}

/** Jour d'un instant ISO 8601, écrit en toutes lettres selon la langue. */
export function formaterJour(iso: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { dateStyle: "long" }).format(new Date(iso));
}
