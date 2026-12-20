/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesTraiteur = {
  references: (locataire: string) => ["traiteur", locataire, "references"] as const,
  mesDemandes: (locataire: string) => ["traiteur", locataire, "mes-demandes"] as const,
  pageMesDemandes: (locataire: string, page: number) => ["traiteur", locataire, "mes-demandes", page] as const,
  demandes: (locataire: string) => ["traiteur", locataire, "demandes"] as const,
  demandesDuSite: (locataire: string, siteId: string, etats: readonly string[], page: number) =>
    ["traiteur", locataire, "demandes", siteId, etats.join(","), page] as const,
  demande: (locataire: string, demandeId: string) => ["traiteur", locataire, "demandes", "detail", demandeId] as const,
  mets: (locataire: string, page: number) => ["traiteur", locataire, "mets", page] as const,
  denrees: (locataire: string, texte: string) => ["traiteur", locataire, "denrees", texte] as const,
  parametres: (locataire: string) => ["traiteur", locataire, "parametres"] as const,
  imputation: (locataire: string) => ["traiteur", locataire, "parametres", "imputation"] as const,
};
