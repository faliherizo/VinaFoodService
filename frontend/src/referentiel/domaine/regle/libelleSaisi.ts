/** Libellé d'une langue à préremplir dans un formulaire ; vide si le catalogue ou la valeur n'en porte pas (MT-04 bis). */
export function libelleSaisi(libelles: Readonly<Record<string, string>>, langue: string): string {
  return libelles[langue] ?? "";
}
