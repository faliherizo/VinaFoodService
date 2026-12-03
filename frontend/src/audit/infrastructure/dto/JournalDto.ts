export interface EntreeJournalDto {
  readonly rang: number;
  readonly horodatage: string;
  readonly acteur: string;
  readonly domaine: string;
  readonly objet: string;
  readonly version: number;
  readonly contenu: Readonly<Record<string, string>>;
  readonly empreinte: string;
}

export interface EcartDto {
  readonly chemin: string;
  readonly nature: "AJOUT" | "RETRAIT" | "MODIFICATION";
  readonly avant?: string | null;
  readonly apres?: string | null;
}

export interface PageDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export interface VerificationDto {
  readonly estIntegre: boolean;
  readonly entrees: number;
  readonly premierRangAltere?: number | null;
}
