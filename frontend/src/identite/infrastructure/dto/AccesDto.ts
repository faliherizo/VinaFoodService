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
