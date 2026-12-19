/** Formes rendues par l'API des anomalies (VF-31) ; les collections peuvent être absentes. */
export interface AnomalieDto {
  readonly cle: string;
  readonly type: string;
  readonly gravite: string;
  readonly etat: string;
  readonly site: { readonly id: string; readonly nom: string | null };
  readonly objet: { readonly nature: string; readonly cle: string; readonly nom: string | null };
  readonly jour: string;
  readonly facteurs?: readonly { readonly code: string; readonly valeur: string }[];
  readonly faussees?: readonly string[];
  readonly lien: { readonly ecran: string; readonly siteId: string; readonly jour: string };
}

export interface AnomaliesDto {
  readonly anomalies: { readonly elements?: readonly AnomalieDto[]; readonly page: number; readonly totalPages: number; readonly total: number };
  readonly depuis: string;
  readonly aExaminer: number;
  readonly sites?: readonly { readonly id: string; readonly nom: string | null }[];
  readonly indisponibles?: readonly string[];
}

/** Paramètres des anomalies rendus par l'API (VF-39) ; la liste peut être absente. */
export interface BorneAnomalieDto {
  readonly valeur: number;
  readonly unite: string;
  readonly minimum: number;
  readonly maximum: number;
  readonly parDefaut: number;
}

export interface ParametresAnomaliesDto {
  readonly reglages?: readonly { readonly type: string; readonly actif: boolean; readonly seuil: BorneAnomalieDto; readonly fenetre: BorneAnomalieDto }[];
  readonly version: number;
}
