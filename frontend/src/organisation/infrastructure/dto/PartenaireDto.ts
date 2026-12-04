export interface PartenaireDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly nature: string;
  readonly numeroExterne?: string | null;
}
