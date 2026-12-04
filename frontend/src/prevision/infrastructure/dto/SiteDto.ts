/** Champs lus de `GET /api/v1/installations` ; les autres sont ignorés. */
export interface SiteDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly estActive: boolean;
}
