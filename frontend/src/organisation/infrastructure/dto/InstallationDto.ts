export interface InstallationDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly activeDu: string;
  readonly activeAu?: string | null;
  readonly estActive: boolean;
  readonly typeId?: string | null;
}
