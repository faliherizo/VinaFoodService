/** Réponses de l'API de reprise (`/api/v1/integration/reprises`), telles que reçues. */
export interface TypeRepriseDto {
  readonly type: string;
  readonly colonnes: readonly { readonly nomFr: string; readonly nomEn: string; readonly obligatoire: boolean }[];
  readonly cleNaturelle: string;
  readonly accepteDateOuverture: boolean;
}

export interface LotRepriseDto {
  readonly id: string;
  readonly numero: number;
  readonly type: string;
  readonly activer: boolean;
  readonly dateOuverture?: string | null;
  readonly etat: "VALIDE" | "VALIDE_AVEC_ERREURS" | "REJETE" | "APPLIQUE";
  readonly lignes: { readonly total: number; readonly aAppliquer: number; readonly inchangees: number; readonly appliquees: number;
    readonly rejetees: number };
  readonly deposeLe: string;
  readonly appliqueLe?: string | null;
  readonly applications: number;
  readonly version: number;
}

export interface LigneLotDto {
  readonly numero: number;
  readonly statut: "A_APPLIQUER" | "INCHANGEE" | "APPLIQUEE" | "REJETEE";
  readonly cle: string;
  readonly erreurs: readonly { readonly colonne?: string | null; readonly code: string }[];
}

export interface PageDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}
