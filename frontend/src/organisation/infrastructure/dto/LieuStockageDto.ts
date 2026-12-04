export interface LieuStockageDto {
  readonly id: string;
  readonly installationId: string;
  readonly code: string;
  readonly nom: string;
  readonly typeId?: string | null;
}
