/** `GET /api/v1/acces/annuaire` : un organisme sans annuaire configuré peut rendre des champs nuls. */
export interface ParametresAnnuaireDto {
  readonly estActif: boolean;
  readonly url?: string | null;
  readonly baseRecherche?: string | null;
  readonly attributIdentifiant?: string | null;
  readonly baseGroupes?: string | null;
  readonly compteService?: string | null;
  readonly certificatAutorite?: string | null;
  readonly secretServiceConfigure: boolean;
  readonly version: number;
}

/** Corps du `PUT /api/v1/acces/annuaire` : sans l'état du secret ni la version, portée par `If-Match`. */
export interface DemandeParametresAnnuaireDto {
  readonly estActif: boolean;
  readonly url: string;
  readonly baseRecherche: string;
  readonly attributIdentifiant: string;
  readonly baseGroupes: string;
  readonly compteService: string;
  readonly certificatAutorite: string;
}

export interface CorrespondanceGroupeDto {
  readonly id: string;
  readonly groupe: string;
  readonly roleId: string;
}

export interface PlageReseauDto {
  readonly id: string;
  readonly plage: string;
  readonly libelle: string;
}

/** Forme commune des collections paginées de l'API (`PageReponse`) : `{elements, page, taille, total, totalPages}`. */
export interface PageDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}
