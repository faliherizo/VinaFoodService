export interface CycleResumeDto {
  readonly id: string;
  readonly siteId: string;
  readonly nom: string;
  readonly dureeJours: number;
  readonly debut: string;
  readonly etat: "BROUILLON" | "VALIDE" | "PUBLIE";
}

export interface CycleDto extends CycleResumeDto {
  readonly exceptions?: readonly { readonly jour: number; readonly journeeThematiqueId: string }[] | null;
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
