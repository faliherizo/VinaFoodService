/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesOrganisation = {
  installations: (locataire: string) => ["organisation", locataire, "installations"] as const,
  tout: (locataire: string) => ["organisation", locataire] as const,
  types: (locataire: string) => ["organisation", locataire, "types"] as const,
  typesLieux: (locataire: string) => ["organisation", locataire, "types-lieux"] as const,
  regions: (locataire: string) => ["organisation", locataire, "regions"] as const,
  parametres: (locataire: string) => ["organisation", locataire, "parametres"] as const,
  installation: (locataire: string, installation: string) => ["organisation", locataire, "installations", installation] as const,
  lieux: (locataire: string, installation: string) =>
    ["organisation", locataire, "installations", installation, "lieux-stockage"] as const,
  partenaires: (locataire: string) => ["organisation", locataire, "partenaires"] as const,
  affectations: (locataire: string, partenaire: string) =>
    ["organisation", locataire, "partenaires", partenaire, "affectations"] as const,
};
