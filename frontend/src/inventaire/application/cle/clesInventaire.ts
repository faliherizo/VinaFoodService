import type { Periode } from "../../domaine/modele/Inventaire";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesInventaire = {
  tout: (locataire: string) => ["inventaire", locataire] as const,
  references: (locataire: string) => ["inventaire", locataire, "references"] as const,
  parametres: (locataire: string) => ["inventaire", locataire, "parametres"] as const,
  valeurs: (locataire: string) => ["inventaire", locataire, "valeurs"] as const,
  site: (locataire: string, siteId: string) => ["inventaire", locataire, "site", siteId] as const,
  synthese: (locataire: string, siteId: string) => ["inventaire", locataire, "site", siteId, "synthese"] as const,
  positions: (locataire: string, siteId: string, page: number) => ["inventaire", locataire, "site", siteId, "positions", page] as const,
  mouvements: (locataire: string, siteId: string, periode: Periode, page: number) =>
    ["inventaire", locataire, "site", siteId, "mouvements", periode.du, periode.au, page] as const,
  bilan: (locataire: string, siteId: string, periode: Periode, page: number) =>
    ["inventaire", locataire, "site", siteId, "bilan", periode.du, periode.au, page] as const,
  prises: (locataire: string, siteId: string, page: number) => ["inventaire", locataire, "site", siteId, "prises", page] as const,
  lots: (locataire: string, siteId: string, filtre: { readonly aEcheance: boolean; readonly numero: string }, page: number) =>
    ["inventaire", locataire, "site", siteId, "lots", filtre.aEcheance, filtre.numero, page] as const,
  referencesCongelation: (locataire: string, siteId: string) => ["inventaire", locataire, "site", siteId, "references-congelation"] as const,
  congelations: (locataire: string, siteId: string, tout: boolean, page: number) =>
    ["inventaire", locataire, "site", siteId, "congelations", tout, page] as const,
  prise: (locataire: string, priseId: string) => ["inventaire", locataire, "prise", priseId] as const,
  lignes: (locataire: string, priseId: string, page: number) => ["inventaire", locataire, "prise", priseId, "lignes", page] as const,
};
