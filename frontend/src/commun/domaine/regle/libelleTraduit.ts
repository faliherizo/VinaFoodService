import type { Libelles } from "../modele/Libelles";

const LANGUE_REFERENCE = "fr-CA";

/** Libellé dans la langue demandée, sinon en langue de référence, sinon le code (jamais une cellule vide). */
export function libelleTraduit(libelles: Libelles, langue: string, code: string): string {
  return libelles[langue] ?? libelles[LANGUE_REFERENCE] ?? code;
}
