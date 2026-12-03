import type { Disposition } from "../modele/Retention";

/** Approbation d'une demande de disposition : qui, quand, combien d'archives détruites. */
export interface ApprobationDisposition {
  readonly par: string;
  readonly le: string;
  readonly volume: number;
}

/** Approbation complète d'une demande, ou rien si elle est encore en attente (l'API renseigne les trois ensemble). */
export function approbationDe(disposition: Disposition): ApprobationDisposition | null {
  if (disposition.approuveePar === null || disposition.approuveeLe === null || disposition.volume === null) return null;
  return { par: disposition.approuveePar, le: disposition.approuveeLe, volume: disposition.volume };
}
