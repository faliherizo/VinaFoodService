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
  readonly delaiEcheanceJours?: number | null;
  readonly version: number;
}

export interface ParametresDemandeDto {
  readonly seuilEcart: number | null;
  readonly comptageAveugle: boolean;
  readonly delaiEcheanceJours?: number | null;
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

export interface LotDto {
  readonly id: string;
  readonly denreeId: string;
  readonly code?: string | null;
  readonly nom?: string | null;
  readonly uniteId: string;
  readonly numero?: string | null;
  readonly quantiteRestante: number;
  readonly peremption?: string | null;
  readonly congeleLe?: string | null;
  readonly lieu?: { readonly id: string; readonly nom?: string | null } | null;
  readonly echeance?: string | null;
}

export interface LotDemandeDto {
  readonly denreeId: string;
  readonly quantite: number | null;
  readonly uniteId: string;
  readonly peremption: string | null;
  readonly numero: string | null;
  readonly lieuId: string | null;
}

export interface ReferencesCongelationDto {
  readonly lieux?: readonly { readonly id: string; readonly code: string; readonly nom: string }[] | null;
  readonly durees?: readonly ReferenceDto[] | null;
  readonly surplus?: readonly {
    readonly id: string; readonly nomMets: string; readonly portions: number; readonly portionsCongelables: number;
    readonly jour: string; readonly utiliserAuPlusTard: string;
  }[] | null;
}

export interface CongelationDto {
  readonly id: string;
  readonly produit: {
    readonly type: string; readonly nom: string; readonly denreeId?: string | null; readonly lotId?: string | null;
    readonly numeroLot?: string | null; readonly surplusId?: string | null;
  };
  readonly quantite: number;
  readonly restante: number;
  readonly uniteId?: string | null;
  readonly congeleLe: string;
  readonly duree: { readonly id: string; readonly code: string };
  readonly emplacement: { readonly lieuId: string; readonly nomLieu: string; readonly precision?: string | null };
  readonly utiliserAuPlusTard: string;
  readonly echeance?: string | null;
  readonly auteur?: string | null;
  readonly enregistreLe: string;
}

export interface CongelationDemandeDto {
  readonly surplusId: string | null;
  readonly denreeId: string | null;
  readonly lotId: string | null;
  readonly quantite: number | null;
  readonly uniteId: string | null;
  readonly congeleLe: string | null;
  readonly dureeId: string | null;
  readonly lieuId: string | null;
  readonly precision: string | null;
}
