const deuxChiffres = (valeur: number) => String(valeur).padStart(2, "0");

/** Instant ISO → valeur d'un champ `datetime-local`, à l'heure locale du poste. */
export function versSaisieLocale(iso: string): string {
  const date = new Date(iso);
  return `${String(date.getFullYear())}-${deuxChiffres(date.getMonth() + 1)}-${deuxChiffres(date.getDate())}T${deuxChiffres(date.getHours())}`
    + `:${deuxChiffres(date.getMinutes())}`;
}

/** Valeur d'un champ `datetime-local` → instant ISO ; vide ou illisible : `null` (le serveur la refuse sur son champ). */
export function depuisSaisieLocale(saisie: string): string | null {
  const date = new Date(saisie);
  return Number.isNaN(date.getTime()) ? null : date.toISOString();
}
