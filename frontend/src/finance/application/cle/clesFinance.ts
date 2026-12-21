import type { SensTransferts } from "../../domaine/modele/Finance";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesFinance = {
  tout: (locataire: string) => ["finance", locataire] as const,
  references: (locataire: string) => ["finance", locataire, "references"] as const,
  parametres: (locataire: string) => ["finance", locataire, "parametres"] as const,
  denrees: (locataire: string, texte: string) => ["finance", locataire, "denrees", texte] as const,
  mets: (locataire: string, page: number) => ["finance", locataire, "mets", page] as const,
  transferts: (locataire: string, siteId: string, sens: SensTransferts, page: number) =>
    ["finance", locataire, "transferts", siteId, sens, page] as const,
  transfert: (locataire: string, id: string) => ["finance", locataire, "transfert", id] as const,
  lots: (locataire: string, siteId: string, denreeId: string) => ["finance", locataire, "lots", siteId, denreeId] as const,
};
