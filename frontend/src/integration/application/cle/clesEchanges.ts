import type { EtatEnvoi } from "../../domaine/modele/Echanges";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesEchanges = {
  tout: (locataire: string) => ["echanges", locataire] as const,
  protocoles: (locataire: string) => ["echanges", locataire, "protocoles"] as const,
  fournisseurs: (locataire: string) => ["echanges", locataire, "fournisseurs"] as const,
  hotes: (locataire: string) => ["echanges", locataire, "hotes"] as const,
  connecteurs: (locataire: string, page: number) => ["echanges", locataire, "connecteurs", page] as const,
  journal: (locataire: string, fournisseur: string, page: number) => ["echanges", locataire, "journal", fournisseur, page] as const,
  envois: (locataire: string, etat: EtatEnvoi | "", page: number) => ["echanges", locataire, "envois", etat, page] as const,
  avis: (locataire: string, commande: string, page: number) => ["echanges", locataire, "avis", commande, page] as const,
  detailAvis: (locataire: string, id: string) => ["echanges", locataire, "avis", "detail", id] as const,
};
