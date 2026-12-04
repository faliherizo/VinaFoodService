import type { FiltresListes, StatutLigne } from "../../domaine/modele/Tarification";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesTarification = {
  tout: (locataire: string) => ["tarification", locataire] as const,
  references: (locataire: string) => ["tarification", locataire, "references"] as const,
  parametres: (locataire: string) => ["tarification", locataire, "parametres"] as const,
  quarantaine: (locataire: string) => ["tarification", locataire, "quarantaine"] as const,
  listes: (locataire: string, filtres: FiltresListes, page: number) => ["tarification", locataire, "listes", filtres, page] as const,
  liste: (locataire: string, id: string) => ["tarification", locataire, "liste", id] as const,
  lignes: (locataire: string, id: string, statut: StatutLigne | "", page: number) =>
    ["tarification", locataire, "liste", id, "lignes", statut, page] as const,
  contrats: (locataire: string, fournisseurId: string, page: number) => ["tarification", locataire, "contrats", fournisseurId, page] as const,
  contrat: (locataire: string, id: string) => ["tarification", locataire, "contrat", id] as const,
};
