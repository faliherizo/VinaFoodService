/** Réponses et demandes de l'API de l'inventaire (VF-11, contrat de la fiche) ; un champ facultatif peut manquer ou valoir `null`. */
export interface ReferenceDto {
  readonly id: string;
  readonly code: string;
  readonly libelles?: Readonly<Record<string, string>> | null;
  readonly estEnVigueur?: boolean | null;
}

export interface ReferencesInventaireDto {
  readonly motifs?: readonly ReferenceDto[] | null;
  readonly periodicites?: readonly ReferenceDto[] | null;
  readonly unites?: readonly ReferenceDto[] | null;
}

export interface ParametresInventaireDto {
  readonly seuilEcart: number;
  readonly comptageAveugle: boolean;
  readonly version: number;
}

export interface ParametresDemandeDto {
  readonly seuilEcart: number | null;
  readonly comptageAveugle: boolean;
}

export interface ValeurSiteDto {
  readonly siteId: string;
  readonly code: string;
  readonly nom: string;
  readonly valeur: number;
  readonly nombreDenrees: number;
}

export interface SyntheseSiteDto {
  readonly siteId: string;
  readonly valeur: number;
  readonly nombreDenrees: number;
  readonly nombreNegatifs: number;
  readonly nombreHorsSeuil: number;
  readonly seuilEcart: number;
  readonly dernierePrise?: { readonly id: string; readonly periodiciteId: string; readonly termineeLe: string; readonly ecartValeur: number } | null;
  readonly priseEnCours?: { readonly id: string; readonly periodiciteId: string; readonly commenceeLe: string;
    readonly commenceePar?: string | null } | null;
}

export interface DernierComptageDto {
  readonly quantite: number;
  readonly le: string;
  readonly ecart: number;
  readonly ecartPourcentage?: number | null;
  readonly estHorsSeuil: boolean;
}

export interface PositionDenreeDto {
  readonly denreeId: string;
  readonly code: string;
  readonly nom: string;
  readonly unitePrincipaleId: string;
  readonly theorique: number;
  readonly valeur: number;
  readonly coutUnitaire: number;
  readonly dernierComptage?: DernierComptageDto | null;
  readonly alerte?: string | null;
}

export interface MouvementDto {
  readonly id: string;
  readonly nature: string;
  readonly denreeId: string;
  readonly nomDenree?: string | null;
  readonly quantite: number;
  readonly uniteId: string;
  readonly coutUnitaire: number;
  readonly valeur: number;
  readonly motifId?: string | null;
  readonly commentaire?: string | null;
  readonly origine?: { readonly type: string; readonly id: string } | null;
  readonly auteur?: string | null;
  readonly survenuLe: string;
}

export interface QuantiteValeurDto {
  readonly quantite: number;
  readonly valeur: number;
}

export interface LigneBilanDto {
  readonly denreeId: string;
  readonly code: string;
  readonly nom: string;
  readonly unitePrincipaleId: string;
  readonly entrees: QuantiteValeurDto;
  readonly utilisations: QuantiteValeurDto;
  readonly corrections: QuantiteValeurDto;
}

export interface PriseResumeDto {
  readonly id: string;
  readonly periodiciteId: string;
  readonly etat: string;
  readonly commenceeLe: string;
  readonly commenceePar?: string | null;
  readonly termineeLe?: string | null;
  readonly comptees: number;
  readonly aCompter: number;
}

export interface PriseDto extends PriseResumeDto {
  readonly siteId: string;
  readonly aConfirmer: number;
  readonly comptageAveugle: boolean;
  readonly seuilEcart: number;
}

export interface LignePriseDto {
  readonly denreeId: string;
  readonly code: string;
  readonly nom: string;
  readonly unitePrincipaleId: string;
  readonly unites?: readonly string[] | null;
  readonly quantite?: number | null;
  readonly aConfirmer: boolean;
  readonly theorique?: number | null;
  readonly ecart?: number | null;
  readonly ecartPourcentage?: number | null;
}

export interface PageDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
}

export interface IdentifiantDto {
  readonly id: string;
}

export interface AjustementDemandeDto {
  readonly denreeId: string;
  readonly quantite: number | null;
  readonly uniteId: string;
  readonly motifId: string;
  readonly commentaire: string | null;
}

export interface ComptageDemandeDto {
  readonly quantite: number | null;
  readonly uniteId: string;
  readonly confirme: boolean;
}
