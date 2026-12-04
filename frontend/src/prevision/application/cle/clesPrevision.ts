/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesPrevision = {
  contingents: (locataire: string) => ["prevision", locataire, "contingents"] as const,
  sites: (locataire: string) => ["prevision", locataire, "sites"] as const,
  previsions: (locataire: string) => ["prevision", locataire, "previsions"] as const,
  prevision: (locataire: string, siteId: string, du: string, au: string) =>
    ["prevision", locataire, "previsions", siteId, du, au] as const,
  facteurs: (locataire: string) => ["prevision", locataire, "facteurs"] as const,
  facteursDuSite: (locataire: string, siteId: string, du: string, au: string) =>
    ["prevision", locataire, "facteurs", siteId, du, au] as const,
  types: (locataire: string) => ["prevision", locataire, "types"] as const,
  parametres: (locataire: string) => ["prevision", locataire, "parametres"] as const,
};
