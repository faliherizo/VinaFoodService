/**
 * Formats selon la langue de l'interface, par `Intl` seulement (normes §3.3) : jamais une date ISO, un nombre brut ou une liste
 * concaténée à l'écran.
 */

/** Date civile « AAAA-MM-JJ » (sans heure) selon la langue ; lue en UTC pour qu'aucun fuseau ne la décale d'un jour. */
export function formaterDateCivile(iso: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { dateStyle: "long", timeZone: "UTC" }).format(new Date(`${iso}T00:00:00Z`));
}

/** Nombre entier ou décimal selon la langue (séparateurs de milliers et décimales). */
export function formaterNombre(valeur: number, langue: string): string {
  return new Intl.NumberFormat(langue).format(valeur);
}

/** Énumération selon la langue (« A, B et C », « A, B and C »). */
export function formaterListe(elements: readonly string[], langue: string): string {
  return new Intl.ListFormat(langue, { style: "long", type: "conjunction" }).format(elements);
}
