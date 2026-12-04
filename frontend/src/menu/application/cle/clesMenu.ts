/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesMenu = {
  cycles: (locataire: string) => ["menu", locataire, "cycles"] as const,
  pageCycles: (locataire: string, siteId: string, page: number) => ["menu", locataire, "cycles", "liste", siteId, page] as const,
  cycle: (locataire: string, id: string) => ["menu", locataire, "cycles", id] as const,
  calendrier: (locataire: string, id: string, du: string) => ["menu", locataire, "cycles", id, "calendrier", du] as const,
  calage: (locataire: string, siteId: string, debut: string) => ["menu", locataire, "calage", siteId, debut] as const,
  journees: (locataire: string) => ["menu", locataire, "journees-thematiques"] as const,
  sites: (locataire: string) => ["menu", locataire, "sites"] as const,
};
