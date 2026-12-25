import type { FiltresCommandes } from "../../domaine/modele/Commande";
import type { FiltresReceptions } from "../../domaine/modele/Reception";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesApprovisionnement = {
  sites: (locataire: string) => ["approvisionnement", locataire, "sites"] as const,
  unites: (locataire: string) => ["approvisionnement", locataire, "unites"] as const,
  fournisseurs: (locataire: string, siteId: string, jour: string) => ["approvisionnement", locataire, "fournisseurs", siteId, jour] as const,
  commandes: (locataire: string) => ["approvisionnement", locataire, "commandes"] as const,
  pageCommandes: (locataire: string, filtres: FiltresCommandes, page: number) =>
    ["approvisionnement", locataire, "commandes", "liste", filtres.siteId, filtres.fournisseurId, filtres.statut, page] as const,
  commande: (locataire: string, id: string) => ["approvisionnement", locataire, "commandes", id] as const,
  canal: (locataire: string, fournisseurId: string) => ["approvisionnement", locataire, "canaux", fournisseurId] as const,
  receptions: (locataire: string) => ["approvisionnement", locataire, "receptions"] as const,
  pageReceptions: (locataire: string, filtres: FiltresReceptions, page: number) =>
    ["approvisionnement", locataire, "receptions", "liste", filtres.siteId, filtres.fournisseurId, page] as const,
  reception: (locataire: string, commandeId: string) => ["approvisionnement", locataire, "receptions", commandeId] as const,
  motifsRetour: (locataire: string) => ["approvisionnement", locataire, "motifs-retour"] as const,
  lieuxReception: (locataire: string, commandeId: string) => ["approvisionnement", locataire, "receptions", commandeId, "lieux"] as const,
  substituts: (locataire: string, commandeId: string, recherche: string) =>
    ["approvisionnement", locataire, "receptions", commandeId, "substituts", recherche] as const,
  photoConstat: (locataire: string, commandeId: string, photoId: string) =>
    ["approvisionnement", locataire, "photos-constat", commandeId, photoId] as const,
};
