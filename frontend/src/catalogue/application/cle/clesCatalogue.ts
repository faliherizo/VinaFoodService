import type { FiltresCatalogue } from "../../domaine/modele/Denree";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesCatalogue = {
  denrees: (locataire: string) => ["catalogue", locataire, "denrees"] as const,
  page: (locataire: string, filtres: FiltresCatalogue, page: number) => ["catalogue", locataire, "denrees", "liste", filtres, page] as const,
  denree: (locataire: string, id: string) => ["catalogue", locataire, "denrees", id] as const,
  references: (locataire: string) => ["catalogue", locataire, "references"] as const,
};
