import type { DemandeCoutVersion } from "../../domaine/modele/Cout";
import type { FiltresBottin, Substitutions } from "../../domaine/modele/Recette";

/** Paramètres d'une lecture de version : portions à produire (absentes : celles de base) et composantes choisies (EF-02). */
export interface LectureVersion {
  readonly portions: number | null;
  readonly substitutions: Substitutions;
}

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesRecette = {
  tout: (locataire: string) => ["recette", locataire] as const,
  references: (locataire: string) => ["recette", locataire, "references"] as const,
  denrees: (locataire: string, recherche: string) => ["recette", locataire, "denrees", recherche] as const,
  bottin: (locataire: string, filtres: FiltresBottin, page: number) => ["recette", locataire, "bottin", filtres, page] as const,
  recette: (locataire: string, id: string) => ["recette", locataire, "recette", id] as const,
  version: (locataire: string, id: string, numero: number, lecture: LectureVersion) =>
    ["recette", locataire, "recette", id, "version", numero, lecture.portions, lecture.substitutions] as const,
  parametresNutrition: (locataire: string) => ["recette", locataire, "nutrition", "parametres"] as const,
  /** Toutes les valeurs nutritives du tenant : une nouvelle unité « gramme » les change toutes. */
  nutritions: (locataire: string) => ["recette", locataire, "nutrition", "versions"] as const,
  nutrition: (locataire: string, id: string, numero: number, substitutions: Substitutions) =>
    ["recette", locataire, "nutrition", "versions", id, numero, substitutions] as const,
  sitesCout: (locataire: string) => ["recette", locataire, "cout", "sites"] as const,
  coutsBottin: (locataire: string, siteId: string, recetteIds: readonly string[]) =>
    ["recette", locataire, "cout", "bottin", siteId, recetteIds] as const,
  coutVersion: (locataire: string, id: string, numero: number, demande: DemandeCoutVersion) =>
    ["recette", locataire, "cout", "version", id, numero, demande.siteId, demande.portions, demande.substitutions] as const,
  photos: (locataire: string, id: string) => ["recette", locataire, "recette", id, "photos"] as const,
  /** Le binaire d'une photographie ne change jamais : seul son texte se modifie. */
  contenuPhoto: (locataire: string, id: string, photoId: string) => ["recette", locataire, "recette", id, "photos", photoId, "contenu"] as const,
};
