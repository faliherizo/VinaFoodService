interface OrganisationDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

export interface ReferencesDto {
  readonly fournisseurs?: readonly OrganisationDto[] | null;
  readonly sites?: readonly OrganisationDto[] | null;
  readonly perimetre?: "TENANT" | "FOURNISSEUR" | "SITES" | null;
}

export interface ParametresDto {
  readonly seuilVariation: number;
  readonly version: number;
}

export interface ResumeQuarantaineDto {
  readonly lignesEnQuarantaine: number;
  readonly listesEnExamen: number;
  readonly listesRejetees: number;
}

export interface ListePrixDto {
  readonly id: string;
  readonly fournisseurId: string;
  readonly enVigueurLe: string;
  readonly finVigueur?: string | null;
  readonly source: "FICHIER" | "API";
  readonly etat: "APPLIQUEE" | "EN_EXAMEN" | "REJETEE";
  readonly nombreLignes: number;
  readonly enQuarantaine: number;
  readonly enErreur: number;
  readonly chargeeLe: string;
  readonly version?: number | null;
}

export interface LignePrixDto {
  readonly numero: number;
  readonly codeProduit: string;
  readonly prixSaisi: string;
  readonly articleId?: string | null;
  readonly denreeId?: string | null;
  readonly designation?: string | null;
  readonly format?: string | null;
  readonly ancienPrix?: number | null;
  readonly prix?: number | null;
  readonly variation?: number | null;
  readonly statut: "APPLIQUEE" | "EN_QUARANTAINE" | "ACCEPTEE" | "REJETEE" | "EN_ERREUR";
  readonly erreurs?: readonly { readonly colonne?: string | null; readonly code: string }[] | null;
  readonly motif?: string | null;
}

export interface ResultatChargementDto {
  readonly id: string;
  readonly etat: "APPLIQUEE" | "EN_EXAMEN" | "REJETEE";
  readonly nombreLignes: number;
  readonly enQuarantaine: number;
  readonly enErreur: number;
}

export interface ContratDto {
  readonly id: string;
  readonly fournisseurId: string;
  readonly numero: string;
  readonly debut: string;
  readonly fin: string;
  readonly siteIds?: readonly string[] | null;
  readonly nombrePrixConvenus: number;
  readonly etat: "A_VENIR" | "EN_VIGUEUR" | "ECHU";
  readonly version?: number | null;
  readonly prixConvenus?: readonly {
    readonly articleId: string;
    readonly codeProduit: string;
    readonly designation: string;
    readonly format: string;
    readonly prix: number;
    readonly tolerance: number;
  }[] | null;
}

/** Forme commune des collections paginées du serveur. */
export interface PageDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}

export interface IdentifiantCreeDto {
  readonly id: string;
}
