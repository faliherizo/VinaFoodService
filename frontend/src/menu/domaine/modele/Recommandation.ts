import type { EtatCycle } from "./Cycle";

/** Facteur publié d'une recommandation (ADR 0104) : code stable traduit par le client, valeur brute publiée par le serveur. */
export interface FacteurRecommandation {
  readonly code: string;
  readonly valeur: string;
}

/** Mets nommé d'une proposition. */
export interface MetsPropose {
  readonly recetteId: string;
  readonly nom: string;
}

/**
 * Changement proposé à un repas du cycle (EF-26, EF-48, EF-49) ; `remplace` nul : ajout. Un réemploi de surplus est **daté**
 * (`datee`, `surplusId`) : l'accepter enregistre la décision sans modifier le cycle.
 */
export interface Proposition {
  readonly cle: string;
  readonly strategie: string;
  readonly jour: number;
  readonly typeRepasId: string;
  readonly date: string;
  readonly remplace: MetsPropose | null;
  readonly propose: MetsPropose;
  readonly surplusId: string | null;
  readonly datee: boolean;
  readonly gain: number;
  readonly facteurs: readonly FacteurRecommandation[];
}

/** Surplus du site pour lequel aucun réemploi n'a été trouvé ; la suite conseillée est de le congeler avant une date. */
export interface ReemploiIntrouvable {
  readonly surplusId: string;
  readonly recetteId: string;
  readonly nom: string;
  readonly portions: number;
  readonly congelerAvant: string | null;
  readonly facteurs: readonly FacteurRecommandation[];
}

/** Recommandations d'une stratégie pour un cycle, sur l'horizon `du`–`au`, à la version lue du cycle (ADR 0040). */
export interface Recommandations {
  readonly cycleId: string;
  readonly version: number;
  readonly etat: EtatCycle;
  readonly modifiable: boolean;
  readonly strategie: string;
  readonly strategies: readonly string[];
  readonly du: string;
  readonly au: string;
  readonly propositions: readonly Proposition[];
  readonly introuvables: readonly ReemploiIntrouvable[];
  readonly facteurs: readonly FacteurRecommandation[];
}

/** Demande de recommandations ; `date` vide : jour de l'horloge du serveur ; `horizonJours` vide : horizon par défaut. */
export interface DemandeRecommandations {
  readonly cycleId: string;
  readonly strategie: string;
  readonly date: string;
  readonly horizonJours: string;
}

export type NatureDecision = "ACCEPTEE" | "REFUSEE";

/** Décision d'une personne sur une proposition, sur la version lue du cycle ; date et horizon : ceux de la lecture. */
export interface DecisionAPrendre {
  readonly demande: DemandeRecommandations;
  readonly cle: string;
  readonly decision: NatureDecision;
  readonly motif: string | null;
  readonly version: number;
}

/** Décision enregistrée, telle que tracée (EF-27, ADR 0104). */
export interface DecisionEnregistree {
  readonly id: string;
  readonly strategie: string;
  readonly decision: NatureDecision;
  readonly jour: number;
  readonly typeRepasId: string;
  readonly date: string;
  readonly remplaceId: string | null;
  /** Noms publiés avec la décision, s'il y en a ; à défaut, le client nomme les mets qu'il connaît. */
  readonly remplaceNom: string | null;
  readonly proposeId: string;
  readonly proposeNom: string | null;
  readonly surplusId: string | null;
  readonly motif: string | null;
  readonly facteurs: readonly FacteurRecommandation[];
  readonly versionCycle: number;
  readonly decidePar: string;
  readonly decideLe: string;
}
