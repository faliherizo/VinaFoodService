/** Facteur d'une quantité recommandée, tel que la prévision le publie (ADR 0104), dans l'ordre du calcul. */
export type SourceRecommandation = "FREQUENTATION" | "POPULARITE" | "CONSOMMATION" | "SURPLUS" | "EXCLUSIONS";

export interface FacteurRecommandation {
  readonly source: SourceRecommandation;
  readonly retenu: boolean;
  readonly valeur: number;
  readonly effet: number;
  readonly observations: number;
}

/** Portions recommandées d'un mets (VF-18, EF-25), leur intervalle, la stratégie et ses facteurs (EF-64). */
export interface QuantiteRecommandee {
  readonly portions: number;
  readonly minimum: number;
  readonly maximum: number;
  readonly strategie: string;
  readonly repli: boolean;
  readonly facteurs: readonly FacteurRecommandation[];
}

/** Un mets du repas : au menu approuvé ou planifié par le chef ; sans nom ni quantité s'il a quitté le bottin. */
export interface MetsRecommande {
  readonly recetteId: string;
  readonly nom: string | null;
  readonly auMenu: boolean;
  readonly quantite: QuantiteRecommandee | null;
}

/** Présences prévues du repas, base des quantités. */
export interface PresencesPrevues {
  readonly prevision: number;
  readonly minimum: number;
  readonly maximum: number;
  readonly repli: boolean;
}

/** Recommandation d'un repas : présences prévues (nulles si le repas n'est pas prévu), menu approuvé ou non, mets. */
export interface RecommandationRepas {
  readonly menuPublie: boolean;
  readonly presences: PresencesPrevues | null;
  readonly mets: readonly MetsRecommande[];
}

/** Demande : site, jour, repas, et mets planifiés à ajouter à ceux du menu. */
export interface DemandeRecommandation {
  readonly siteId: string;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly recettes: readonly string[];
}
