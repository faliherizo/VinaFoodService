/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesOrganisation = {
  installations: (locataire: string) => ["organisation", locataire, "installations"] as const,
  tout: (locataire: string) => ["organisation", locataire] as const,
  types: (locataire: string) => ["organisation", locataire, "types"] as const,
  parametres: (locataire: string) => ["organisation", locataire, "parametres"] as const,
  unites: (locataire: string, installation: string) => ["organisation", locataire, "installations", installation, "unites"] as const,
};
