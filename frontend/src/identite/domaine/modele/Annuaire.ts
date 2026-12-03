/**
 * Paramètres de l'annuaire LDAPS de l'organisme (VM-06, ADR 0045). Le secret du compte de service n'est jamais lisible ni saisissable :
 * l'exploitation le dépose au coffre, la lecture dit seulement s'il est configuré.
 */
export interface ParametresAnnuaire {
  readonly estActif: boolean;
  readonly url: string;
  readonly baseRecherche: string;
  readonly attributIdentifiant: string;
  readonly baseGroupes: string;
  readonly compteService: string;
  readonly certificatAutorite: string;
  readonly secretServiceConfigure: boolean;
  /** Version lue, renvoyée en `If-Match` au remplacement (ADR 0040). */
  readonly version: number;
}

/** Saisie des paramètres : les mêmes champs, sans l'état du secret ni la version. */
export type SaisieParametresAnnuaire = Omit<ParametresAnnuaire, "secretServiceConfigure" | "version">;

/** Correspondance d'un groupe de l'Active Directory (DN) à un rôle du tenant (CA-5). */
export interface CorrespondanceGroupe {
  readonly id: string;
  readonly groupe: string;
  readonly roleId: string;
}

export type NouvelleCorrespondance = Omit<CorrespondanceGroupe, "id">;

/** Plage réseau interne (CIDR) : hors de toutes les plages, le second facteur est exigé (CA-7). */
export interface PlageReseau {
  readonly id: string;
  readonly plage: string;
  readonly libelle: string;
}

export type NouvellePlage = Omit<PlageReseau, "id">;

/** Page d'une liste paginée côté serveur. */
export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
}
