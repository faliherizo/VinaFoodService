/** Clés de cache, toujours préfixées du tenant. */
export const clesNotification = {
  destinataires: (locataire: string) => ["notification", locataire, "destinataires"] as const,
  boite: (locataire: string, page: number) => ["notification", locataire, "boite", page] as const,
};
