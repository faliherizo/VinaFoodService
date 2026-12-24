/** Réponses de l'API du coût de revient (VF-06, VF-88) telles que reçues, réduites à ce qu'affichent le bottin et la fiche. */
export interface SiteCoutDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

export interface OffreCoutDto {
  readonly fournisseur?: string | null;
}

export interface LigneCoutRecetteDto {
  readonly rang: number;
  readonly denree?: string | null;
  readonly cout?: number | null;
  readonly cause?: string | null;
  readonly offre?: OffreCoutDto | null;
}

export interface CoutRecetteDto {
  readonly recetteId: string;
  readonly portions: number;
  readonly cout: number;
  readonly coutParPortion: number;
  readonly estPartiel: boolean;
  readonly devise: string;
  readonly intervalle?: string | null;
  readonly lignes?: readonly LigneCoutRecetteDto[] | null;
}

export interface CoutVersionDto {
  readonly cout: CoutRecetteDto;
  readonly lot: { readonly portions: number; readonly cout: number };
}
