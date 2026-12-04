/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesPrevision = {
  contingents: (locataire: string) => ["prevision", locataire, "contingents"] as const,
  sites: (locataire: string) => ["prevision", locataire, "sites"] as const,
};
