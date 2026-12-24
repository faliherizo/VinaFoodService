export interface SiteDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

export interface ReferenceDto {
  readonly id: string;
  readonly code: string;
  readonly libelles?: Readonly<Record<string, string>> | null;
}

/** Sous-ensemble des références du bottin utilisé par le coût. */
export interface ReferencesRecetteDto {
  readonly typesPlat?: readonly ReferenceDto[] | null;
  readonly unites?: readonly ReferenceDto[] | null;
}

export interface FournisseurSiteDto {
  readonly id: string;
  readonly nom?: string | null;
}

export interface OffreRetenueDto {
  readonly fournisseurId: string;
  readonly fournisseur?: string | null;
  readonly articleId: string;
  readonly codeProduit: string;
  readonly format?: string | null;
  readonly prix: number;
  readonly coutUnitaire: number;
}

export interface LigneCoutDto {
  readonly rang: number;
  readonly denreeId: string;
  readonly denree?: string | null;
  readonly quantite?: number | null;
  readonly uniteId?: string | null;
  readonly cout?: number | null;
  readonly cause?: string | null;
  readonly offre?: OffreRetenueDto | null;
}

export interface CoutRecetteDto {
  readonly recetteId: string;
  readonly nom: string;
  readonly typePlatId: string;
  readonly version: number;
  readonly portions: number;
  readonly cout: number;
  readonly coutParPortion: number;
  readonly estPartiel: boolean;
  readonly devise: string;
  readonly intervalle?: string | null;
  readonly lignes?: readonly LigneCoutDto[] | null;
}

export interface PageCoutsDto {
  readonly elements: readonly CoutRecetteDto[];
  readonly page: number;
  readonly totalPages: number;
}

export interface BornesDto {
  readonly typePlatId: string;
  readonly borneBasse: number;
  readonly borneHaute: number;
  readonly devise: string;
  readonly version: number;
}
