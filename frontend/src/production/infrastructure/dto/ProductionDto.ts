/** Champs lus de `GET /api/v1/installations` ; les autres sont ignorés. */
export interface SiteDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly estActive: boolean;
}

export interface ReferenceDto {
  readonly id: string;
  readonly code: string;
  readonly libelles?: Readonly<Record<string, string>>;
  readonly enVigueur: boolean;
}

export interface LieuDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly typeId?: string | null;
}

export interface ReferencesProductionDto {
  readonly typesRepas?: readonly ReferenceDto[];
  readonly categoriesPerte?: readonly ReferenceDto[];
  readonly causesPerte?: readonly ReferenceDto[];
  readonly unites?: readonly ReferenceDto[];
  readonly lieux?: readonly LieuDto[];
  readonly cataloguesManquants?: readonly string[];
}

export interface PageDto<T> {
  readonly elements?: readonly T[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}

export interface MetsDto {
  readonly id: string;
  readonly nom: string;
}

export interface DenreeDto {
  readonly id: string;
  readonly nom: string;
  readonly unitePrincipaleId: string;
}

export interface LigneProductionDto {
  readonly id: string;
  readonly typeRepasId: string;
  readonly recetteId: string;
  readonly nomMets: string;
  readonly planifiee: number;
  readonly produite?: number | null;
  readonly servie?: number | null;
  readonly ecartPourcentage?: number | null;
  readonly motifEcart?: string | null;
  readonly etat: string;
  readonly saisiePar: string;
  readonly saisieLe: string;
}

export interface JourneeProductionDto {
  readonly siteId: string;
  readonly jour: string;
  readonly seuilEcartPourcentage: number;
  readonly productions?: readonly LigneProductionDto[];
}

export interface SurplusDto {
  readonly id: string;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly recetteId: string;
  readonly nomMets: string;
  readonly portions: number;
  readonly utiliserAuPlusTard: string;
  readonly lieuId: string;
  readonly nomLieu?: string | null;
  readonly reemploi: string;
}

export interface PerteDto {
  readonly id: string;
  readonly jour: string;
  readonly typeRepasId?: string | null;
  readonly objet: { readonly nature: string; readonly id: string; readonly nom: string };
  readonly quantite: number;
  readonly uniteId?: string | null;
  readonly categorieId: string;
  readonly causeId: string;
  readonly lieuId?: string | null;
  readonly commentaire?: string | null;
  readonly valeur?: number | null;
  readonly valeurPartielle?: boolean;
  readonly depassementConfirme?: boolean;
  readonly correction?: { readonly perteId: string; readonly motif: string } | null;
  readonly saisieLe: string;
}

export interface ParametresProductionDto {
  readonly seuilEcartPourcentage: number;
  readonly dureeConservationSurplusJours: number;
  readonly version: number;
}

export interface IdentifiantCreeDto {
  readonly id: string;
}
