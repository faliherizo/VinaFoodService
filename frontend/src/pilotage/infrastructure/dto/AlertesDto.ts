/** Formes rendues par l'API des alertes (VF-14) ; les collections peuvent être absentes. */
export interface AlerteDto {
  readonly cle: string;
  readonly type: string;
  readonly gravite: string;
  readonly etat: string;
  readonly site: { readonly id: string; readonly nom: string | null };
  readonly objet: { readonly nature: string; readonly id: string; readonly nom: string | null };
  readonly echeance: string | null;
  readonly facteurs?: readonly { readonly code: string; readonly valeur: string }[];
  readonly lien: { readonly ecran: string; readonly siteId: string; readonly objetId: string };
}

export interface AlertesDto {
  readonly alertes: { readonly elements?: readonly AlerteDto[]; readonly page: number; readonly totalPages: number; readonly total: number };
  readonly sites?: readonly { readonly id: string; readonly nom: string | null }[];
  readonly indisponibles?: readonly string[];
}

export interface ParametresAlertesDto {
  readonly reglages?: readonly {
    readonly type: string; readonly actif: boolean; readonly seuil: number; readonly unite: string; readonly minimum: number;
    readonly maximum: number; readonly parDefaut: number;
  }[];
  readonly niveaux?: readonly {
    readonly denreeId: string; readonly nomDenree: string | null; readonly unitePrincipaleId: string | null;
    readonly siteId: string | null; readonly quantite: number;
  }[];
  readonly version: number;
}

export interface DenreeAlerteDto {
  readonly id: string;
  readonly nom: string | null;
  readonly unitePrincipaleId: string | null;
}

/** Cible d'un abonnement (VF-50) ; `siteId` nul : tous les sites. */
export interface CibleAbonnementDto {
  readonly siteId: string | null;
  readonly type: string;
}

export interface MesAbonnementsDto {
  readonly cibles?: readonly CibleAbonnementDto[];
  readonly sites?: readonly { readonly id: string; readonly nom: string | null; readonly types?: readonly string[] }[];
}

export interface AbonnementsRolesDto {
  readonly roles?: readonly { readonly id: string; readonly nom: string; readonly cibles?: readonly CibleAbonnementDto[] }[];
  readonly sites?: readonly { readonly id: string; readonly nom: string | null }[];
}

/** Nombre de mes avis non lus (VF-56). */
export interface AvisNonLusDto {
  readonly nonLus: number;
}

export interface MesAvisDto {
  readonly avis: {
    readonly elements?: readonly {
      readonly id: string; readonly type: string; readonly siteId: string; readonly nomSite: string | null; readonly lien: string;
      readonly emisLe: string; readonly lu: boolean;
    }[];
    readonly page: number; readonly totalPages: number; readonly total: number;
  };
  readonly nonLus: number;
}

/** Canal de mes avis tel que l'API le rend (VF-59). */
export interface CanalAvisDto {
  readonly adresse?: string | null;
  readonly courriel?: boolean;
  readonly consentiLe?: string | null;
  readonly retireLe?: string | null;
  readonly langue?: string;
  readonly plafondQuotidien?: number;
}

/** Plafond quotidien des courriels d'avis tel que l'API le rend (VF-59). */
export interface PlafondCourrielsDto {
  readonly plafondQuotidien: number;
  readonly minimum: number;
  readonly maximum: number;
}
