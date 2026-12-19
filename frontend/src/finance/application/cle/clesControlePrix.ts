import type { EtatDemande, FiltresControle } from "../../domaine/modele/ControlePrix";

/** Clés de cache du contrôle des prix, préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesControlePrix = {
  tout: (locataire: string) => ["controle-prix", locataire] as const,
  references: (locataire: string) => ["controle-prix", locataire, "references"] as const,
  controle: (locataire: string, filtres: FiltresControle, page: number) =>
    ["controle-prix", locataire, "controle", filtres.semaine, filtres.fournisseurId, filtres.ecartsSeulement, page] as const,
  commande: (locataire: string, numero: string) => ["controle-prix", locataire, "commande", numero] as const,
  demandes: (locataire: string, etat: EtatDemande | "", page: number) => ["controle-prix", locataire, "demandes", etat, page] as const,
  demande: (locataire: string, id: string) => ["controle-prix", locataire, "demande", id] as const,
  parametres: (locataire: string) => ["controle-prix", locataire, "parametres"] as const,
  pieces: (locataire: string, demandeId: string) => ["controle-prix", locataire, "demande", demandeId, "pieces"] as const,
};
