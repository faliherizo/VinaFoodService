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

/** Période d'appartenance telle que la publie l'API (ADR 0201). */
export interface PeriodeAppartenanceDto {
  readonly rattachement: "DONNEUR_ORDRE" | "ORGANISATION_PARTENAIRE";
  readonly partenaireId?: string | null;
  readonly debut: string;
  readonly fin?: string | null;
}

/** Rattachement en vigueur (AUCUN : aucun accès) et historique daté (VF-01c, ADR 0201). */
export interface OrganisationUtilisateurDto {
  readonly rattachement: "DONNEUR_ORDRE" | "ORGANISATION_PARTENAIRE" | "AUCUN";
  readonly partenaireId?: string | null;
  readonly depuis?: string | null;
  readonly periodes: readonly PeriodeAppartenanceDto[];
}
