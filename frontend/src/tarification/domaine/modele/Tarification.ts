/** Organisation partenaire de nature fournisseur (VF-01b). */
export interface Fournisseur {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

/** Site du tenant, desservi par un contrat d'approvisionnement. */
export interface Site {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

/**
 * Périmètre de l'utilisateur dans la tarification (VF-03b, ADR 0139), résolu par le serveur : tout le tenant, le fournisseur auquel
 * il est rattaché (ses listes de prix), ou ses sites (prix et contrats des fournisseurs qui les desservent).
 */
export type Perimetre = "TENANT" | "FOURNISSEUR" | "SITES";

export interface References {
  readonly fournisseurs: readonly Fournisseur[];
  readonly sites: readonly Site[];
  readonly perimetre: Perimetre;
}

/** État d'une liste de prix : appliquée, en examen (lignes en quarantaine) ou rejetée (au moins une ligne en erreur). */
export type EtatListe = "APPLIQUEE" | "EN_EXAMEN" | "REJETEE";

export type SourceListe = "FICHIER" | "API";

export const STATUTS_LIGNE = ["APPLIQUEE", "EN_QUARANTAINE", "ACCEPTEE", "REJETEE", "EN_ERREUR"] as const;

export type StatutLigne = (typeof STATUTS_LIGNE)[number];

export type EtatContrat = "A_VENIR" | "EN_VIGUEUR" | "ECHU";

/** Liste de prix d'un fournisseur ; sans fin de vigueur, elle n'est pas encore remplacée par une liste plus récente. */
export interface ListePrix {
  readonly id: string;
  readonly fournisseurId: string;
  readonly enVigueurLe: string;
  readonly finVigueur: string | null;
  readonly source: SourceListe;
  readonly etat: EtatListe;
  readonly nombreLignes: number;
  readonly enQuarantaine: number;
  readonly enErreur: number;
  readonly chargeeLe: string;
}

/** Liste lue avec sa version, exigée pour l'examen d'une ligne (ADR 0040). */
export interface ListePrixDetail extends ListePrix {
  readonly version: number;
}

/** Erreur d'une ligne du fichier ; la colonne est absente quand toute la ligne est en cause. */
export interface ErreurLigne {
  readonly colonne: string | null;
  readonly code: string;
}

export interface LignePrix {
  readonly numero: number;
  readonly codeProduit: string;
  readonly prixSaisi: string;
  readonly designation: string | null;
  readonly format: string | null;
  readonly ancienPrix: number | null;
  readonly prix: number | null;
  /** Variation en pourcentage, signée (+27,3 : hausse). */
  readonly variation: number | null;
  readonly statut: StatutLigne;
  readonly erreurs: readonly ErreurLigne[];
  readonly motif: string | null;
}

/** Taille maximale d'un fichier de liste de prix, en octets (1 Mio) : la borne du serveur (LecteurCsv). */
export const TAILLE_MAXIMALE_FICHIER = 1_048_576;

export interface ResultatChargement {
  readonly id: string;
  readonly etat: EtatListe;
  readonly nombreLignes: number;
  readonly enQuarantaine: number;
  readonly enErreur: number;
}

export interface ResumeQuarantaine {
  readonly lignesEnQuarantaine: number;
  readonly listesEnExamen: number;
  readonly listesRejetees: number;
}

export interface ParametresTarification {
  readonly seuilVariation: number;
  readonly version: number;
}

export interface Contrat {
  readonly id: string;
  readonly fournisseurId: string;
  readonly numero: string;
  readonly debut: string;
  readonly fin: string;
  readonly siteIds: readonly string[];
  readonly nombrePrixConvenus: number;
  readonly etat: EtatContrat;
}

export interface PrixConvenu {
  readonly articleId: string;
  readonly codeProduit: string;
  readonly designation: string;
  readonly format: string;
  readonly prix: number;
  readonly tolerance: number;
}

export interface ContratDetail extends Contrat {
  readonly version: number;
  readonly prixConvenus: readonly PrixConvenu[];
}

export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

/** Filtres de la liste des listes de prix ; un fournisseur vide : tous. */
export interface FiltresListes {
  readonly fournisseurId: string;
  readonly quarantaine: boolean;
}

export const TOUTES_LES_LISTES: FiltresListes = { fournisseurId: "", quarantaine: false };

export const LISTES_EN_QUARANTAINE: FiltresListes = { fournisseurId: "", quarantaine: true };

/** Liste à charger : le fichier est envoyé tel quel (`text/csv`), contrôlé par le serveur. */
export interface NouvelleListe {
  readonly fournisseurId: string;
  readonly enVigueurLe: string;
  readonly fichier: Blob;
}

/** Saisie d'un contrat ; les dates sont au format ISO (AAAA-MM-JJ). */
export interface NouveauContrat {
  readonly fournisseurId: string;
  readonly numero: string;
  readonly debut: string;
  readonly fin: string;
  readonly siteIds: readonly string[];
}

/** Saisie telle que tapée : le serveur valide le prix et la tolérance (erreurs par champ). */
export interface NouveauPrixConvenu {
  readonly codeProduit: string;
  readonly prix: string;
  readonly tolerance: string;
}

/** Références avant leur lecture : aucune, et le périmètre le plus étroit, pour ne proposer aucune écriture d'avance. */
export const AUCUNE_REFERENCE: References = { fournisseurs: [], sites: [], perimetre: "SITES" };
