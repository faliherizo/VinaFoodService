import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Types de champ proposés par la plateforme (MT-06 b, règle 1). */
export const TYPES_CHAMP = ["TEXTE", "NOMBRE", "DATE", "BOOLEEN", "LISTE"] as const;

export interface Champ {
  readonly code: string;
  readonly libelles: Libelles;
  readonly type: string;
  readonly estObligatoire: boolean;
  readonly longueurMaximale?: number | null;
  readonly minimum?: number | null;
  readonly maximum?: number | null;
  readonly catalogueId?: string | null;
}

export interface VersionFormulaire {
  readonly numero: number;
  readonly champs: readonly Champ[];
  readonly redigePar: string;
  readonly publiePar?: string | null;
}

export interface Formulaire {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly versions: readonly VersionFormulaire[];
}

/** Champ tel que saisi dans l'éditeur : textes bruts, contrôlés par le serveur. */
export interface ChampSaisi {
  readonly code: string;
  readonly libelle: string;
  readonly type: string;
  readonly estObligatoire: boolean;
  readonly longueurMaximale: string;
  readonly minimum: string;
  readonly maximum: string;
  readonly catalogueId: string;
}

export interface NouveauFormulaire {
  readonly code: string;
  readonly libelleFr: string;
  readonly champs: readonly ChampSaisi[];
}

export interface CatalogueTenant {
  readonly id: string;
  readonly code: string;
}
