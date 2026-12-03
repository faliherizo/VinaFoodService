/** Clés de cache, toujours préfixées du tenant. */
export const clesIncident = {
  tout: (locataire: string) => ["incident", locataire] as const,
  seuils: (locataire: string) => ["incident", locataire, "seuils"] as const,
  registre: (locataire: string, page: number) => ["incident", locataire, "registre", page] as const,
  evenement: (locataire: string, id: string) => ["incident", locataire, "evenement", id] as const,
};
