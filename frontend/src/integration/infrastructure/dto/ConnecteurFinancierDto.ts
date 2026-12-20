/** Contrats JSON du connecteur financier (VF-27) ; les instants absents peuvent être omis ou nuls. */
export interface ConnecteurFinancierDto {
  readonly reglage: {
    readonly protocole: string;
    readonly adresse?: string | null;
    readonly jeton?: string | null;
    readonly secret?: string | null;
    readonly capacites: readonly string[];
    readonly frequenceBudgetsHeures: number;
    readonly frequenceFacturesHeures: number;
    readonly actif: boolean;
  };
  readonly sante: {
    readonly dernierSucces?: string | null;
    readonly dernierEchec?: string | null;
    readonly dernierCode?: string | null;
    readonly echecsConsecutifs: number;
    readonly ouvertJusqua?: string | null;
  };
  readonly prochains: { readonly budgets?: string | null; readonly factures?: string | null; readonly paiements?: string | null };
  readonly fraicheur: { readonly dernierChargement?: string | null; readonly dernierEchec?: string | null; readonly enRetard: boolean };
  readonly version: number;
}

export interface EnvoiComptableDto {
  readonly id: string;
  readonly type: string;
  readonly fait: string;
  readonly reference: string;
  readonly suivi: {
    readonly etat: string;
    readonly essais: number;
    readonly prochainEssai?: string | null;
    readonly dernierCode?: string | null;
    readonly programmeLe: string;
    readonly envoyeLe?: string | null;
  };
}

export interface ChargementComptableDto {
  readonly id: string;
  readonly type: string;
  readonly declenchement: string;
  readonly debut: string;
  readonly fin: string;
  readonly echec?: string | null;
  readonly compteurs: { readonly lues: number; readonly importees: number; readonly dejaPresentes: number; readonly rejetees: number };
}

export interface LigneRejeteeDto {
  readonly rang: number;
  readonly reference?: string | null;
  readonly motif: string;
}

export interface CorrespondanceDto {
  readonly type: string;
  readonly code: string;
  readonly interne: string;
}

export interface ProfilODataDto {
  readonly collections: Readonly<Record<string, string>>;
  readonly champs: Readonly<Record<string, string>>;
  readonly filtreIncremental: string;
  readonly envoiSecret: string;
  readonly version: number;
}
