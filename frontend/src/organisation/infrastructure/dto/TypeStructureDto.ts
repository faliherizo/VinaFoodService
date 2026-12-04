export interface TypeStructureDto {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly estEnVigueur: boolean;
}
