import type { EtatEnvoiComptable, TypeCorrespondance } from "../../domaine/modele/ConnecteurFinancier";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesConnecteurFinancier = {
  tout: (locataire: string) => ["financier", locataire] as const,
  connecteur: (locataire: string) => ["financier", locataire, "connecteur"] as const,
  protocoles: (locataire: string) => ["financier", locataire, "protocoles"] as const,
  profil: (locataire: string) => ["financier", locataire, "profil"] as const,
  correspondances: (locataire: string, type: TypeCorrespondance | "", page: number) =>
    ["financier", locataire, "correspondances", type, page] as const,
  objets: (locataire: string, type: TypeCorrespondance) => ["financier", locataire, "objets", type] as const,
  envois: (locataire: string, etat: EtatEnvoiComptable | "", page: number) => ["financier", locataire, "envois", etat, page] as const,
  chargements: (locataire: string, page: number) => ["financier", locataire, "chargements", page] as const,
  rejets: (locataire: string, chargement: string, page: number) => ["financier", locataire, "rejets", chargement, page] as const,
};
