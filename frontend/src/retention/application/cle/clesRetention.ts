/** Clés de cache, toujours préfixées du tenant. */
export const clesRetention = {
  tout: (locataire: string) => ["retention", locataire] as const,
  durees: (locataire: string) => ["retention", locataire, "durees"] as const,
  purges: (locataire: string, page: number) => ["retention", locataire, "purges", page] as const,
  dispositions: (locataire: string, page: number) => ["retention", locataire, "dispositions", page] as const,
  archives: (locataire: string, categorie: string, page: number) => ["retention", locataire, "archives", categorie, page] as const,
  archive: (locataire: string, document: string) => ["retention", locataire, "archive", document] as const,
};
