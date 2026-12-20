/** États et natures tels que l'API les écrit. */
type EtatDemandeDto = "SOUMISE" | "PRECISION_DEMANDEE" | "ACCEPTEE" | "REFUSEE" | "SERVIE" | "ANNULEE";
type NatureArticleDto = "METS" | "DENREE";

/** Formes JSON de l'API du traiteur (`/api/v1/traiteur`) ; un champ facultatif peut être absent ou nul. */
export interface ReferenceTraiteurDto {
  readonly id: string;
  readonly code: string;
  readonly libelles?: Readonly<Record<string, string>> | null;
  readonly enVigueur: boolean;
}

export interface SiteTraiteurDto {
  readonly id: string;
  readonly nom: string;
}

export interface ReferencesTraiteurDto {
  readonly typesTraiteur?: readonly ReferenceTraiteurDto[] | null;
  readonly unites?: readonly ReferenceTraiteurDto[] | null;
  readonly sites?: readonly SiteTraiteurDto[] | null;
  readonly delaiMinimalHeures: number;
  readonly avisCourrielResident?: boolean | null;
  readonly cataloguesManquants?: readonly string[] | null;
}

export interface PageTraiteurDto<T> {
  readonly elements?: readonly T[] | null;
  readonly page: number;
  readonly taille: number;
  readonly total: number;
}

export interface MaDemandeDto {
  readonly id: string;
  readonly siteId: string;
  readonly nomSite: string;
  readonly typeTraiteurId: string;
  readonly date: string;
  readonly heure: string;
  readonly personnes: number;
  readonly lieu: string;
  readonly restrictions?: string | null;
  readonly remarques?: string | null;
  readonly etat: EtatDemandeDto;
  readonly message?: string | null;
  readonly demandeeLe: string;
  readonly courrielAvis?: string | null;
}

export interface DemandeAExaminerDto {
  readonly id: string;
  readonly typeTraiteurId: string;
  readonly date: string;
  readonly heure: string;
  readonly personnes: number;
  readonly demandeur?: string | null;
  readonly etat: EtatDemandeDto;
  readonly demandeeLe: string;
  readonly avisCourriel?: boolean | null;
}

export interface LigneProposeeDto {
  readonly nature: NatureArticleDto;
  readonly objetId: string;
  readonly nom: string;
  readonly quantite: number;
  readonly uniteId?: string | null;
}

export interface CoutEstimeDto {
  readonly montant?: number | null;
  readonly estPartiel: boolean;
}

export interface EtapeDemandeDto {
  readonly etat: EtatDemandeDto;
  readonly le: string;
  readonly message?: string | null;
}

export interface DetailDemandeDto {
  readonly id: string;
  readonly siteId: string;
  readonly typeTraiteurId: string;
  readonly date: string;
  readonly heure: string;
  readonly personnes: number;
  readonly lieu: string;
  readonly restrictions?: string | null;
  readonly remarques?: string | null;
  readonly etat: EtatDemandeDto;
  readonly demandeur?: string | null;
  readonly demandeeLe: string;
  readonly message?: string | null;
  readonly proposition?: readonly LigneProposeeDto[] | null;
  readonly coutEstime?: CoutEstimeDto | null;
  readonly historique?: readonly EtapeDemandeDto[] | null;
  readonly avisCourriel?: boolean | null;
  readonly coutService?: CoutServiceTraiteurDto | null;
}

export interface CoutServiceTraiteurDto {
  readonly reference: string;
  readonly categorie: CategorieImputationDto;
  readonly etabliLe: string;
  readonly valeurSorties?: number | null;
  readonly forfaitParPersonne?: number | null;
  readonly personnes?: number | null;
  readonly montant?: number | null;
}

export type CategorieImputationDto = "CONSOMMATION" | "ENGAGEMENT" | "AUCUNE";

export interface ForfaitTraiteurDto {
  readonly typeTraiteurId: string;
  readonly montantParPersonne: number;
}

export interface ImputationTraiteurDto {
  readonly categorie: CategorieImputationDto;
  readonly forfaits?: readonly ForfaitTraiteurDto[] | null;
  readonly version: number;
}

export interface MetsTraiteurDto {
  readonly id: string;
  readonly nom: string;
}

export interface DenreeTraiteurDto {
  readonly id: string;
  readonly nom: string;
  readonly unitePrincipaleId: string;
}

export interface ParametresTraiteurDto {
  readonly delaiMinimalHeures: number;
  readonly avisCourrielResident?: boolean | null;
  readonly version: number;
}

export interface IdentifiantCreeTraiteurDto {
  readonly id: string;
}
