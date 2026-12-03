import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Installation du tenant (MT-03) : un lieu de soins, ouvert le premier jour, fermé à partir de `activeAu`. */
export interface Installation {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly activeDu: string;
  readonly activeAu: string | null;
  readonly estActive: boolean;
  /** Valeur du catalogue désigné par le tenant pour ses types d'installation (MT-04), ou aucune. */
  readonly typeId: string | null;
}

/** Catalogue du tenant pouvant servir de catalogue des types d'installation (aucun nom n'est attendu par le logiciel). */
export interface CatalogueDisponible {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
}

/** Catalogue désigné par le tenant pour typer ses installations (`null` : aucun) et catalogues proposés au choix. */
export interface ParametresOrganisation {
  readonly catalogueTypesInstallationId: string | null;
  readonly catalogues: readonly CatalogueDisponible[];
}

/** Type d'installation : valeur du catalogue désigné par le tenant (MT-04) ; seuls ceux en vigueur s'attribuent. */
export interface TypeInstallation {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly estEnVigueur: boolean;
}

/** Unité de soins rattachée à une installation. */
export interface Unite {
  readonly id: string;
  readonly installationId: string;
  readonly code: string;
  readonly nom: string;
}

/** Saisie commune à une installation et à une unité. */
export interface NouvelleStructure {
  readonly code: string;
  readonly nom: string;
}

/** `activeDu` vide : l'installation ouvre aujourd'hui (date du serveur) ; `typeId` vide : aucun type. */
export interface NouvelleInstallation extends NouvelleStructure {
  readonly activeDu: string;
  readonly typeId: string;
}

/** Une installation se ferme une seule fois. */
export function peutEtreFermee(installation: Installation): boolean {
  return installation.activeAu === null;
}
