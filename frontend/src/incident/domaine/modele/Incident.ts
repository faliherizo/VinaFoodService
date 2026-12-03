/** Seuils de détection appliqués au tenant (ST-12 a) ; `estParDefaut` : ceux de la plateforme. */
export interface Seuils {
  readonly seuil: number;
  readonly fenetreMinutes: number;
  readonly estParDefaut: boolean;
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
