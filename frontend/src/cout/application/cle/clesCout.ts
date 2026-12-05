import type { FiltresCout } from "../../domaine/modele/Cout";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesCout = {
  tout: (locataire: string) => ["cout", locataire] as const,
  couts: (locataire: string) => ["cout", locataire, "couts"] as const,
  pageCouts: (locataire: string, filtres: FiltresCout, page: number) =>
    ["cout", locataire, "couts", filtres.siteId, filtres.date, filtres.typePlatId, page] as const,
  tousFournisseurs: (locataire: string) => ["cout", locataire, "fournisseurs"] as const,
  fournisseurs: (locataire: string, siteId: string, date: string) => ["cout", locataire, "fournisseurs", siteId, date] as const,
  bornes: (locataire: string) => ["cout", locataire, "bornes"] as const,
  sites: (locataire: string) => ["cout", locataire, "sites"] as const,
  references: (locataire: string) => ["cout", locataire, "references"] as const,
};
