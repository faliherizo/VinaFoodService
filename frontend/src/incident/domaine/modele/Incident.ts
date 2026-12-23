/** Règle d'un genre d'activité (ADR 0196) : au-delà de `seuil` dans la fenêtre glissante, un événement est ouvert. */
export interface RegleDetection {
  readonly seuil: number;
  readonly fenetreMinutes: number;
}

/** Règles saisies, une par genre d'activité observé au journal des accès. */
export interface ReglesDetection {
  readonly echecsAuthentification: RegleDetection;
  readonly exports: RegleDetection;
}

/** Bornes admises par le serveur, affichées dans l'aide de chaque champ. */
export interface BornesDetection {
  readonly seuilMaximum: number;
  readonly fenetreMinimaleMinutes: number;
  readonly fenetreMaximaleMinutes: number;
}

/** Règles appliquées au tenant (ADR 0196), versionnées (ADR 0040) ; `estParDefaut` : celles de la plateforme. */
export interface Seuils extends ReglesDetection {
  readonly bornes: BornesDetection;
  readonly version: number;
  readonly estParDefaut: boolean;
}

/** Facteurs publiés par la détection (ADR 0104) : nombre constaté, seuil et fenêtre appliqués. */
export interface Facteurs {
  readonly nombre: number;
  readonly seuil: number;
  readonly fenetreMinutes: number;
}

/** Les six rubriques du signalement (CT-10.15.04 b) ; dates ISO 8601. */
export interface Rubriques {
  readonly renseignementsVises: string;
  readonly circonstances: string;
  readonly periodeDebut: string;
  readonly periodeFin: string;
  readonly priseConnaissance: string;
  readonly personnesConcernees: number;
  readonly personnesAuQuebec: number;
  readonly mesures: string;
}

/** Rubriques saisies : une date vide ou illisible est envoyée nulle, et le serveur refuse alors les rubriques sur leur champ. */
export interface RubriquesSaisies extends Omit<Rubriques, "periodeDebut" | "periodeFin" | "priseConnaissance"> {
  readonly periodeDebut: string | null;
  readonly periodeFin: string | null;
  readonly priseConnaissance: string | null;
}

/** Rapport post-événement (CT-10.15.04 c). */
export interface Rapport {
  readonly causes: string;
  readonly actions: string;
  readonly mesuresPreventives: string;
}

export type StatutEvenement = "OUVERT" | "CLOS";

export interface EvenementSecurite {
  readonly id: string;
  readonly nature: string;
  readonly acteurEnCause: string;
  readonly signaleLe: string;
  readonly statut: StatutEvenement;
  /** Absents pour un événement antérieur à VF-76. */
  readonly facteurs: Facteurs | null;
  readonly rubriques: Rubriques;
  readonly rapport: Rapport | null;
  readonly closLe: string | null;
}

export interface PageEvenements {
  readonly elements: readonly EvenementSecurite[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}
