/** Réponse de `GET /api/v1/prevision/quantites` (VF-18) dans ce que la production en lit ; une liste absente vaut une liste vide. */
export interface FacteurRecommandationDto {
  readonly source: string;
  readonly retenu: boolean;
  readonly valeur: number;
  readonly effet: number;
  readonly observations: number;
}

export interface QuantiteRecommandeeDto {
  readonly portions: number;
  readonly minimum: number;
  readonly maximum: number;
  readonly strategie: string;
  readonly repli: boolean;
  readonly facteurs?: readonly FacteurRecommandationDto[] | null;
}

export interface MetsRecommandeDto {
  readonly recetteId: string;
  readonly nom?: string | null;
  readonly auMenu: boolean;
  readonly quantite?: QuantiteRecommandeeDto | null;
}

export interface FrequentationDto {
  readonly prevision: number;
  readonly minimum: number;
  readonly maximum: number;
  readonly repli: boolean;
}

export interface RecommandationRepasDto {
  readonly menuPublie: boolean;
  readonly frequentation?: FrequentationDto | null;
  readonly mets?: readonly MetsRecommandeDto[] | null;
}
