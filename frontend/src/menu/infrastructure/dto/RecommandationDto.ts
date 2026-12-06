/** Facteur publié d'une recommandation. */
export interface FacteurRecommandationDto {
  readonly code: string;
  readonly valeur: string;
}

export interface MetsProposeDto {
  readonly recetteId: string;
  readonly nom: string;
}

export interface PropositionDto {
  readonly cle: string;
  readonly strategie: string;
  readonly jour: number;
  readonly typeRepasId: string;
  readonly date: string;
  readonly remplace?: MetsProposeDto | null;
  readonly propose: MetsProposeDto;
  readonly surplusId?: string | null;
  readonly datee: boolean;
  readonly gain: number;
  readonly facteurs?: readonly FacteurRecommandationDto[] | null;
}

export interface ReemploiIntrouvableDto {
  readonly surplusId: string;
  readonly recetteId: string;
  readonly nom: string;
  readonly portions: number;
  readonly congelerAvant?: string | null;
  readonly facteurs?: readonly FacteurRecommandationDto[] | null;
}

/** Réponse de `GET /api/v1/menu/cycles/{id}/recommandations` ; les listes absentes valent des listes vides. */
export interface RecommandationsDto {
  readonly cycleId: string;
  readonly version: number;
  readonly etat: string;
  readonly modifiable: boolean;
  readonly strategie: string;
  readonly strategies?: readonly string[] | null;
  readonly du: string;
  readonly au: string;
  readonly propositions?: readonly PropositionDto[] | null;
  readonly introuvables?: readonly ReemploiIntrouvableDto[] | null;
  readonly facteurs?: readonly FacteurRecommandationDto[] | null;
}

/** Corps de `POST …/recommandations/decisions`. */
export interface DemandeDecisionDto {
  readonly strategie: string;
  readonly cle: string;
  readonly decision: string;
  readonly motif: string | null;
  readonly date: string | null;
  readonly horizonJours: number | null;
}

/** Réponse 201 d'une décision : identifiant et version du cycle après la décision. */
export interface DecisionCreeeDto {
  readonly id: string;
  readonly version: number;
}

export interface DecisionDto {
  readonly id: string;
  readonly strategie: string;
  readonly decision: string;
  readonly jour: number;
  readonly typeRepasId: string;
  readonly date: string;
  readonly remplaceId?: string | null;
  /** Facultatifs : noms des mets, s'ils sont publiés. */
  readonly remplaceNom?: string | null;
  readonly proposeId: string;
  readonly proposeNom?: string | null;
  readonly surplusId?: string | null;
  readonly motif?: string | null;
  readonly facteurs?: readonly FacteurRecommandationDto[] | null;
  readonly versionCycle: number;
  readonly decidePar: string;
  readonly decideLe: string;
}
