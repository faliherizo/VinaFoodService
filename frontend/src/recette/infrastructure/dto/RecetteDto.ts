export interface ReferenceDto {
  readonly id: string;
  readonly code: string;
  readonly libelles?: Readonly<Record<string, string>> | null;
  readonly estEnVigueur: boolean;
}

export interface ReferencesDto {
  readonly typesPlat?: readonly ReferenceDto[] | null;
  readonly modesCuisson?: readonly ReferenceDto[] | null;
  readonly ustensiles?: readonly ReferenceDto[] | null;
  readonly unites?: readonly ReferenceDto[] | null;
  readonly allergenes?: readonly ReferenceDto[] | null;
  readonly categories?: readonly ReferenceDto[] | null;
}

export interface DenreeProposeeDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly unitePrincipaleId: string;
  readonly unites?: readonly string[] | null;
}

type EtatRecetteDto = "ACTIVE" | "PROPOSEE" | "BROUILLON";

export interface AllergeneDto {
  readonly allergeneId: string;
  readonly presence: "CONTIENT" | "TRACES";
}

export interface RecetteResumeDto {
  readonly id: string;
  readonly nom: string;
  readonly typePlatId: string;
  readonly etat: EtatRecetteDto;
  readonly versionActive?: number | null;
  readonly versionBrouillon?: number | null;
  readonly portionsBase: number;
  readonly estGabarit?: boolean | null;
  readonly allergenes?: readonly AllergeneDto[] | null;
}

export interface JalonsVersionDto {
  readonly numero: number;
  readonly etat: "BROUILLON" | "ACTIVE" | "REMPLACEE";
  readonly creeeLe: string;
  readonly activeeLe?: string | null;
  readonly remplaceeLe?: string | null;
}

export interface RecetteDto {
  readonly id: string;
  readonly nom: string;
  readonly typePlatId: string;
  readonly etat: EtatRecetteDto;
  readonly versionActive?: number | null;
  readonly versionBrouillon?: number | null;
  readonly version: number;
  readonly versions?: readonly JalonsVersionDto[] | null;
}

interface QuantiteDto {
  readonly valeur: number;
  readonly uniteId: string;
}

export interface ComposanteDto {
  readonly denreeId: string;
  readonly code?: string | null;
  readonly nom?: string | null;
  readonly quantite: number;
  readonly uniteId: string;
  readonly allergenes?: readonly AllergeneDto[] | null;
  readonly estPrevue: boolean;
  readonly estRetenue: boolean;
}

export interface IngredientDto {
  readonly rang: number;
  readonly denreeId: string;
  readonly code: string;
  readonly nom: string;
  readonly categorieId?: string | null;
  readonly quantite: number;
  readonly uniteId: string;
  readonly precision?: string | null;
  readonly quantiteAProduire: number;
  readonly enUnitePrincipale?: QuantiteDto | null;
  readonly conversionAbsente?: boolean | null;
  readonly composantes?: readonly ComposanteDto[] | null;
}

export interface VersionRecetteDto extends JalonsVersionDto {
  readonly portionsBase: number;
  readonly portion?: QuantiteDto | null;
  readonly pertePreparation: number;
  readonly perteCuisson: number;
  readonly rendement: number;
  readonly modeCuissonId?: string | null;
  readonly tempsPreparation?: number | null;
  readonly tempsCuisson?: number | null;
  readonly temperatureCuisson?: number | null;
  readonly consigneMaintien?: string | null;
  readonly temperatureMaintien?: number | null;
  readonly dureeMaintien?: number | null;
  readonly echelle: { readonly portions: number; readonly facteur: number };
  readonly estGabarit?: boolean | null;
  readonly ingredients?: readonly IngredientDto[] | null;
  readonly etapes?: readonly string[] | null;
  readonly ustensiles?: readonly { readonly ustensileId: string; readonly nombre: number }[] | null;
  readonly allergenes?: readonly (AllergeneDto & { readonly denrees?: readonly string[] | null })[] | null;
}

/** Forme commune des collections paginées du serveur. */
export interface PageDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}

export interface IdentifiantCreeDto {
  readonly id: string;
}

export interface VersionOuverteDto {
  readonly numero: number;
}

/** Photographie rendue par l'API (VF-04b). */
export interface PhotoDto {
  readonly id: string;
  readonly rang: number;
  readonly texteRemplacement: string;
  readonly typeMedia: string;
  readonly largeur: number;
  readonly hauteur: number;
  readonly octets: number;
  readonly version: number;
}
