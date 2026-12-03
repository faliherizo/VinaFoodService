export interface TypeIdentifiantDto {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly sensibilite: string;
  readonly estActif: boolean;
}
