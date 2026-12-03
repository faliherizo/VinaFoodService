export interface ValeurCatalogueDto {
  readonly id: string;
  readonly catalogueId: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly ordre: number;
  readonly effetDu: string;
  readonly effetAu?: string | null;
  readonly estEnVigueur: boolean;
  readonly estSuspendue: boolean;
}
