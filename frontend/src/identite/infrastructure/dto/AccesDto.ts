export interface AttributionDto {
  readonly id: string;
  readonly roleId: string;
  readonly codeRole: string;
  readonly installationId?: string | null;
}

export interface IdentifiantCreeDto {
  readonly id: string;
}

export interface PageUtilisateursDto {
  readonly elements: readonly { readonly id: string; readonly sujet: string; readonly nomAffiche: string; readonly estActif: boolean }[];
  readonly page: number;
  readonly totalPages: number;
}

/** Paramètres de session lus : la durée absolue est absente ou nulle quand le tenant s'en remet à la plateforme. */
export interface ParametresSessionDto {
  readonly inactiviteMinutes: number;
  readonly dureeAbsolueMinutes?: number | null;
}

/** Organisation partenaire telle que listée par le module organisation (VF-01b). */
export interface OrganisationRattachableDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly nature: string;
  readonly numeroExterne: string | null;
}

/** partenaireId nul : l'utilisateur relève du donneur d'ordre (VF-01c). */
export interface OrganisationUtilisateurDto {
  readonly partenaireId?: string | null;
}
