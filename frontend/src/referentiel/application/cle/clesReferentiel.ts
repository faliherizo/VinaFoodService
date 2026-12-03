/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesReferentiel = {
  typesIdentifiant: (locataire: string) => ["referentiel", locataire, "types-identifiant"] as const,
  catalogues: (locataire: string) => ["referentiel", locataire, "catalogues"] as const,
  catalogue: (locataire: string, catalogue: string) => ["referentiel", locataire, "catalogues", catalogue] as const,
  valeurs: (locataire: string, catalogue: string) => ["referentiel", locataire, "catalogues", catalogue, "valeurs"] as const,
  correspondances: (locataire: string, catalogue: string) =>
    ["referentiel", locataire, "catalogues", catalogue, "correspondances"] as const,
};
