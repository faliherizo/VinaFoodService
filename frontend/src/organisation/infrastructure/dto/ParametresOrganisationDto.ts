export interface ParametresOrganisationDto {
  readonly catalogueTypesInstallationId?: string | null;
  readonly catalogueTypesLieuxId?: string | null;
  readonly catalogues: readonly { readonly id: string; readonly code: string; readonly libelles: Readonly<Record<string, string>> }[];
}
