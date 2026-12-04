export interface AffectationDto {
  readonly id: string;
  readonly installationId: string;
  readonly debut: string;
  readonly fin?: string | null;
  readonly etat: string;
  readonly estOuverte: boolean;
}
