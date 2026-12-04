/** Relevé quotidien des licences d'un tenant (VF-32, ENF-16) : jour du tenant, décomptes et instant du relevé (ISO 8601). */
export interface ReleveLicences {
  readonly jour: string;
  readonly utilisateursActifs: number;
  readonly sitesActifs: number;
  readonly releveLe: string;
}

/** Jours consultés, inclus ; une borne vide n'est pas appliquée. */
export interface CriteresReleves {
  readonly du: string;
  readonly au: string;
}

export interface PageReleves {
  readonly elements: readonly ReleveLicences[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export const TOUS_LES_JOURS: CriteresReleves = { du: "", au: "" };
