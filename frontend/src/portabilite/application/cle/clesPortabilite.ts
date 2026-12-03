/** Clés de cache, toujours préfixées du tenant. */
export const clesPortabilite = {
  tout: (locataire: string) => ["portabilite", locataire] as const,
  exports: (locataire: string, page: number) => ["portabilite", locataire, "exports", page] as const,
};
