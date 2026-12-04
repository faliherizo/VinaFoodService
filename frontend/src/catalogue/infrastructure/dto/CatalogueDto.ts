export interface ReferenceDto {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly estEnVigueur: boolean;
}

export interface ReferencesDto {
  readonly categories?: readonly ReferenceDto[] | null;
  readonly unites?: readonly ReferenceDto[] | null;
  readonly allergenes?: readonly ReferenceDto[] | null;
  readonly fournisseurs?: readonly { readonly id: string; readonly code: string; readonly nom: string }[] | null;
}

export interface AllergeneDenreeDto {
  readonly allergeneId: string;
  readonly presence: "CONTIENT" | "TRACES";
}

export interface DenreeResumeDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly categorieId: string;
  readonly unitePrincipaleId: string;
  readonly nombreFournisseurs: number;
  readonly allergenes?: readonly AllergeneDenreeDto[] | null;
  readonly estActive: boolean;
}

/** Forme commune des collections paginées du serveur. */
export interface PageDenreesDto {
  readonly elements: readonly DenreeResumeDto[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}

export interface ValeursNutritivesDto {
  readonly base: "CENT_GRAMMES" | "PORTION";
  readonly portion?: { readonly valeur: number; readonly uniteId: string } | null;
  readonly source?: string | null;
  readonly reference: string;
  readonly nutriments?: readonly {
    readonly nutriment: string;
    readonly quantite: number;
    readonly unite: string;
    readonly pourcentageValeurQuotidienne?: number | null;
  }[] | null;
}

export interface DenreeDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly categorieId: string;
  readonly unitePrincipaleId: string;
  readonly estActive: boolean;
  readonly version: number;
  readonly allergenes?: readonly AllergeneDenreeDto[] | null;
  readonly valeursNutritives?: ValeursNutritivesDto | null;
  readonly conversions?: readonly { readonly uniteId: string; readonly facteur: number }[] | null;
  readonly articles?: readonly {
    readonly id: string;
    readonly fournisseurId: string;
    readonly codeProduit: string;
    readonly format: string;
    readonly uniteCommandeId: string;
    readonly facteur: number;
    readonly estActif: boolean;
  }[] | null;
}

export interface IdentifiantCreeDto {
  readonly id: string;
}
