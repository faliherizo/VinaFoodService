import type { FiltresBottin } from "../../domaine/modele/Recette";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesRecette = {
  tout: (locataire: string) => ["recette", locataire] as const,
  references: (locataire: string) => ["recette", locataire, "references"] as const,
  denrees: (locataire: string, recherche: string) => ["recette", locataire, "denrees", recherche] as const,
  bottin: (locataire: string, filtres: FiltresBottin, page: number) => ["recette", locataire, "bottin", filtres, page] as const,
  recette: (locataire: string, id: string) => ["recette", locataire, "recette", id] as const,
  version: (locataire: string, id: string, numero: number, portions: number | null) =>
    ["recette", locataire, "recette", id, "version", numero, portions] as const,
};
