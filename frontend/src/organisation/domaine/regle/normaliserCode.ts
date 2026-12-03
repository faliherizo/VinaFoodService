/** Les codes de structure sont en majuscules (règle serveur `CodeStructure`) : la saisie est normalisée, pas refusée. */
export function normaliserCode(saisie: string): string {
  return saisie.trim().toUpperCase();
}
