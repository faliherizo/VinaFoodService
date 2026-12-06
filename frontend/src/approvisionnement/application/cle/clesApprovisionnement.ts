import type { FiltresCommandes } from "../../domaine/modele/Commande";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesApprovisionnement = {
  sites: (locataire: string) => ["approvisionnement", locataire, "sites"] as const,
  unites: (locataire: string) => ["approvisionnement", locataire, "unites"] as const,
  fournisseurs: (locataire: string, siteId: string, jour: string) => ["approvisionnement", locataire, "fournisseurs", siteId, jour] as const,
  commandes: (locataire: string) => ["approvisionnement", locataire, "commandes"] as const,
  pageCommandes: (locataire: string, filtres: FiltresCommandes, page: number) =>
    ["approvisionnement", locataire, "commandes", "liste", filtres.siteId, filtres.fournisseurId, filtres.etat, page] as const,
  commande: (locataire: string, id: string) => ["approvisionnement", locataire, "commandes", id] as const,
  canal: (locataire: string, fournisseurId: string) => ["approvisionnement", locataire, "canaux", fournisseurId] as const,
};
