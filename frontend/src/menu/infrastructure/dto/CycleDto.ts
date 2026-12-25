import type { RepasDto, ValidationDto } from "./CompositionDto";

export interface CycleResumeDto {
  readonly id: string;
  readonly siteId: string;
  readonly nom: string;
  readonly dureeJours: number;
  readonly debut: string;
  readonly etat: "BROUILLON" | "EN_VALIDATION" | "APPROUVE" | "RETOURNE" | "REMPLACE";
  readonly numeroVersion?: number | null;
}

/** Lignée des versions (VF-90) ; absente d'un serveur antérieur : première version. */
export interface LigneeDto {
  readonly numero: number;
  readonly precedenteId?: string | null;
  readonly creeePar?: string | null;
  readonly creeeParNom?: string | null;
  readonly creeeLe?: string | null;
  readonly suivanteId?: string | null;
}

export interface CycleDto extends CycleResumeDto {
  readonly exceptions?: readonly { readonly jour: number; readonly journeeThematiqueId: string }[] | null;
  readonly version?: number | null;
  readonly repas?: readonly RepasDto[] | null;
  readonly validation?: ValidationDto | null;
  readonly lignee?: LigneeDto | null;
  readonly reglesFigeesLe?: string | null;
}

/** Forme commune des collections paginées du serveur. */
export interface PageCyclesDto {
  readonly elements: readonly CycleResumeDto[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}

export interface IdentifiantCreeDto {
  readonly id: string;
}
