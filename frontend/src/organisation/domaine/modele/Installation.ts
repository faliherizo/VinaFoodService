import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Site du tenant (« installation » dans l'API) : ouvert le premier jour, fermé à partir de `activeAu`. */
export interface Installation {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly activeDu: string;
  readonly activeAu: string | null;
  readonly estActive: boolean;
  /** Valeur du catalogue désigné par le tenant pour ses types de site, ou aucune. */
  readonly typeId: string | null;
  readonly regionId: string | null;
  /** Fuseau horaire IANA du site (ex. America/Toronto). */
  readonly fuseau: string;
  /** Couverts par repas, ou non précisée. */
  readonly capacite: number | null;
}

/** Région du tenant : regroupe des sites. */
export interface Region {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

/** Catalogue du tenant pouvant fournir des types (aucun nom n'est attendu par le logiciel). */
export interface CatalogueDisponible {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
}

/** Catalogues désignés par le tenant pour les types de site et de lieu de stockage (`null` : aucun) et catalogues au choix. */
export interface ParametresOrganisation {
  readonly catalogueTypesInstallationId: string | null;
  readonly catalogueTypesLieuxId: string | null;
  readonly catalogues: readonly CatalogueDisponible[];
}

/** Type de site ou de lieu de stockage : valeur d'un catalogue désigné par le tenant ; seuls ceux en vigueur s'attribuent. */
export interface TypeStructure {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly estEnVigueur: boolean;
}

/** Lieu de stockage d'un site (réserve sèche, chambre froide, congélateur…). */
export interface LieuStockage {
  readonly id: string;
  readonly installationId: string;
  readonly code: string;
  readonly nom: string;
  readonly typeId: string | null;
}

/** Saisie commune à une région, un site et un lieu de stockage. */
export interface NouvelleStructure {
  readonly code: string;
  readonly nom: string;
}

/** Champs facultatifs vides : site ouvert aujourd'hui, sans type ni région, au fuseau de la plateforme, capacité non précisée. */
export interface NouvelleInstallation extends NouvelleStructure {
  readonly activeDu: string;
  readonly typeId: string;
  readonly regionId: string;
  readonly fuseau: string;
  readonly capacite: string;
}

/** `typeId` vide : lieu sans type. */
export interface NouveauLieuStockage extends NouvelleStructure {
  readonly typeId: string;
}

/** Désignations des deux catalogues ; `""` retire la désignation de l'usage. */
export interface DesignationCatalogues {
  readonly typesSite: string;
  readonly typesLieux: string;
}

/** Un site se ferme une seule fois. */
export function peutEtreFermee(installation: Installation): boolean {
  return installation.activeAu === null;
}
