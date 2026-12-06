import type { DemandeRecommandation } from "../../domaine/modele/Recommandation";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesProduction = {
  sites: (locataire: string) => ["production", locataire, "sites"] as const,
  references: (locataire: string, siteId: string) => ["production", locataire, "references", siteId] as const,
  mets: (locataire: string, page: number) => ["production", locataire, "mets", page] as const,
  denrees: (locataire: string, texte: string) => ["production", locataire, "denrees", texte] as const,
  journees: (locataire: string) => ["production", locataire, "journees"] as const,
  journee: (locataire: string, siteId: string, jour: string) => ["production", locataire, "journees", siteId, jour] as const,
  surplus: (locataire: string) => ["production", locataire, "surplus"] as const,
  surplusDuJour: (locataire: string, siteId: string, jour: string, page: number) =>
    ["production", locataire, "surplus", siteId, jour, page] as const,
  pertes: (locataire: string) => ["production", locataire, "pertes"] as const,
  pertesDuJour: (locataire: string, siteId: string, jour: string, page: number) =>
    ["production", locataire, "pertes", siteId, jour, page] as const,
  reemplois: (locataire: string, siteId: string, jour: string) => ["production", locataire, "reemplois", siteId, jour] as const,
  parametres: (locataire: string) => ["production", locataire, "parametres"] as const,
  recommandation: (locataire: string, demande: DemandeRecommandation) => ["production", locataire, "recommandations", demande.siteId,
    demande.jour, demande.typeRepasId, demande.recettes.join(",")] as const,
};
