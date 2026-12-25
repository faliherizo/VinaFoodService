type ParametreDto = "FAMILLES" | "ACCORDS" | "SEUIL" | "TYPES_REPAS" | "TYPES_PLAT";
type SeveriteDto = "BLOQUANTE" | "AVERTISSEMENT";

export interface MetsServiDto {
  readonly id: string;
  readonly nom?: string | null;
  readonly typePlatId?: string | null;
  readonly estActif: boolean;
}

export interface SubstitutionDto {
  readonly rang: number;
  readonly denreeId: string;
}

export interface VarianteServieDto {
  readonly recetteId: string;
  readonly substitutions?: readonly SubstitutionDto[] | null;
}

export interface RepasDto {
  readonly jour: number;
  readonly typeRepasId: string;
  readonly choix?: readonly MetsServiDto[] | null;
  readonly variantes?: readonly VarianteServieDto[] | null;
  readonly recommandes?: readonly string[] | null;
}

export interface DenreeGabaritDto {
  readonly id: string;
  readonly nom?: string | null;
}

export interface GabaritMetsDto {
  readonly recetteId: string;
  readonly version: number;
  readonly composantes?: readonly {
    readonly rang: number;
    readonly prevue: DenreeGabaritDto;
    readonly substituts?: readonly DenreeGabaritDto[] | null;
  }[] | null;
}

export interface ParametresCoutDto {
  readonly strategie: string;
  readonly version: number;
  readonly appliquee: string;
  readonly strategies?: readonly string[] | null;
}

export interface ValidationDto {
  readonly soumisPar?: string | null;
  readonly soumisParNom?: string | null;
  readonly soumisLe?: string | null;
  readonly decidePar?: string | null;
  readonly decideParNom?: string | null;
  readonly decideLe?: string | null;
  readonly commentaire?: string | null;
  readonly commentaires?: readonly { readonly jour: number; readonly typeRepasId: string; readonly commentaire: string }[] | null;
}

export interface ReferenceMenuDto {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly estEnVigueur: boolean;
}

export interface ReferencesMenuDto {
  readonly typesRepas?: readonly ReferenceMenuDto[] | null;
  readonly familles?: readonly ReferenceMenuDto[] | null;
  readonly typesPlat?: readonly ReferenceMenuDto[] | null;
  readonly typesSite?: readonly ReferenceMenuDto[] | null;
}

export interface MetsDto {
  readonly id: string;
  readonly nom: string;
  readonly typePlatId?: string | null;
  readonly familles?: readonly string[] | null;
  readonly version: number;
}

/** Forme commune des collections paginées du serveur. */
export interface PageDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
}

export interface StrategieDto {
  readonly code: string;
  readonly parametres: readonly ParametreDto[];
  readonly parametresExiges: readonly ParametreDto[];
  readonly seuilMinimum?: number | null;
  readonly seuilMaximum?: number | null;
}

export interface AccordDto {
  readonly premiere: string;
  readonly seconde: string;
}

export interface ParametresRegleDto {
  readonly familles?: readonly string[] | null;
  readonly accords?: readonly AccordDto[] | null;
  readonly seuil?: number | null;
  readonly typesRepas?: readonly string[] | null;
  readonly typesPlat?: readonly string[] | null;
}

export interface RegleDto {
  readonly id: string;
  readonly strategie: string;
  readonly parametres: ParametresRegleDto;
  readonly severite: SeveriteDto;
  readonly estActive: boolean;
  readonly typeSiteId?: string | null;
  readonly version: number;
}

export interface ControlesDto {
  readonly date: string;
  readonly estBloquant: boolean;
  readonly reglesFigeesLe?: string | null;
  readonly regles: readonly {
    readonly regleId: string;
    readonly strategie: string;
    readonly severite: SeveriteDto;
    readonly statut: "CONFORME" | "NON_CONFORME" | "STRATEGIE_INDISPONIBLE";
    readonly facteurs?: readonly { readonly code: string; readonly valeur: string }[] | null;
    readonly violations?: readonly {
      readonly jour: number;
      readonly typeRepasId: string;
      readonly mets?: readonly string[] | null;
      readonly facteurs?: readonly { readonly code: string; readonly valeur: string }[] | null;
    }[] | null;
  }[];
}

/** Montants sérialisés en nombres JSON (BigDecimal) ; arrondis au cent à l'affichage seulement. */
export interface CoutChoixDto {
  readonly recetteId: string;
  readonly substitutions?: readonly SubstitutionDto[] | null;
  readonly coutParPortion?: number | null;
  readonly estPartiel: boolean;
  readonly cause?: "SANS_VERSION_ACTIVE" | "VARIANTE_NON_PREVUE" | "COUT_PARTIEL" | null;
  readonly part: number;
}

export interface CoutPrevisionnelDto {
  readonly date: string;
  readonly regle: string;
  readonly facteurs?: { readonly strategie: string; readonly repasParPopularite: number; readonly repasPartsEgales: number } | null;
  readonly cout: number;
  readonly estPartiel: boolean;
  readonly moyenneParJour: number;
  readonly jours?: readonly {
    readonly jour: number;
    readonly cout: number;
    readonly estPartiel: boolean;
    readonly repas?: readonly {
      readonly typeRepasId: string;
      readonly cout: number;
      readonly estPartiel: boolean;
      readonly ponderation?: "POPULARITE" | "PARTS_EGALES" | null;
      readonly choix?: readonly CoutChoixDto[] | null;
    }[] | null;
  }[] | null;
  readonly metsIncomplets?: readonly string[] | null;
}

export interface ModificationMenuDto {
  readonly jour: number;
  readonly typeRepasId: string;
  readonly avant?: readonly string[] | null;
  readonly apres?: readonly string[] | null;
  readonly variantesAvant?: readonly VarianteServieDto[] | null;
  readonly variantesApres?: readonly VarianteServieDto[] | null;
  readonly recommandesEcartes?: readonly string[] | null;
  readonly motif?: string | null;
  readonly auteur: string;
  readonly auteurNom?: string | null;
  readonly le: string;
}

/** Popularités prévues des repas du cycle (VF-17) ; une liste absente vaut une liste vide. */
export interface PopularitesCycleDto {
  readonly date: string;
  readonly repas?: readonly {
    readonly jour: number;
    readonly typeRepasId: string;
    readonly dateReference: string;
    readonly estimee: boolean;
    readonly repli: boolean;
    readonly observations: number;
    readonly mets?: readonly { readonly recetteId: string; readonly typePlatId?: string | null; readonly popularite?: number | null }[] | null;
    readonly facteurs?: readonly { readonly source: string; readonly retenu: boolean; readonly valeurs?: readonly string[] | null }[] | null;
  }[] | null;
}
