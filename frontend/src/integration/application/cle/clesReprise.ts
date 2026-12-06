import type { StatutLigne } from "../../domaine/modele/Reprise";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesReprise = {
  tout: (locataire: string) => ["reprise", locataire] as const,
  types: (locataire: string) => ["reprise", locataire, "types"] as const,
  lots: (locataire: string, page: number) => ["reprise", locataire, "lots", page] as const,
  lot: (locataire: string, id: string) => ["reprise", locataire, "lot", id] as const,
  lignes: (locataire: string, id: string, statut: StatutLigne | "", page: number) =>
    ["reprise", locataire, "lot", id, "lignes", statut, page] as const,
};
