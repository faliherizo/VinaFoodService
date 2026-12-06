import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { Reference } from "../modele/Inventaire";

/** Libellé d'une valeur de catalogue dans la langue ; son code si la langue manque, l'identifiant si la valeur est inconnue. */
export function libelleReference(references: readonly Reference[], id: string, langue: string): string {
  const reference = references.find((candidate) => candidate.id === id);
  return reference === undefined ? id : libelleTraduit(reference.libelles, langue, reference.code);
}

/** Valeurs proposées dans une liste de choix : seules celles en vigueur. */
export function enVigueur(references: readonly Reference[]): readonly Reference[] {
  return references.filter((reference) => reference.estEnVigueur);
}
