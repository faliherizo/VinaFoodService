import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/**
 * Liste de valeurs administrée par le tenant (MT-04) : aucune n'est définie par le logiciel. `version` : version lue, renvoyée à
 * la modification pour détecter une édition concurrente (EF-03).
 */
export interface Catalogue {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly version: number;
}

/**
 * Valeur d'un catalogue, en vigueur de `effetDu` inclus à `effetAu` exclu ; jamais supprimée, seulement retirée. `estEnVigueur` :
 * proposée aujourd'hui (dans sa période et non suspendue) ; `estSuspendue` : mise de côté, réversible (MT-04 bis).
 */
export interface ValeurCatalogue {
  readonly id: string;
  readonly catalogueId: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly ordre: number;
  readonly effetDu: string;
  readonly effetAu: string | null;
  readonly estEnVigueur: boolean;
  readonly estSuspendue: boolean;
}

/** Traduction d'un code émis par un système source vers une valeur du catalogue. */
export interface Correspondance {
  readonly id: string;
  readonly catalogueId: string;
  readonly systemeSource: string;
  readonly codeSource: string;
  readonly valeurId: string;
  readonly codeValeur: string;
  readonly effetDu: string;
  readonly effetAu: string | null;
  readonly estEnVigueur: boolean;
}

/** Une page d'une liste paginée côté serveur (normes §5). */
export interface PageDe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
}

/** Libellés saisis : le français est obligatoire, l'anglais facultatif (vide = absent). */
export interface LibellesSaisis {
  readonly francais: string;
  readonly anglais: string;
}

export interface NouveauCatalogue {
  readonly code: string;
  readonly libelles: LibellesSaisis;
}

/** `ordre` et `effetDu` vides : le serveur range la valeur en tête et la met en vigueur aujourd'hui. */
export interface NouvelleValeur {
  readonly code: string;
  readonly libelles: LibellesSaisis;
  readonly ordre: string;
  readonly effetDu: string;
}

/** `effetDu` vide : la correspondance s'applique dès aujourd'hui. */
export interface NouvelleCorrespondance {
  readonly systemeSource: string;
  readonly codeSource: string;
  readonly valeurId: string;
  readonly effetDu: string;
}

/** Libellés et ordre modifiables d'une valeur (son code ne change pas) ; un ordre vide range la valeur en tête. */
export interface ModificationValeur {
  readonly libelles: LibellesSaisis;
  readonly ordre: string;
}

/** Suspendre une valeur proposée ou réactiver une valeur suspendue. */
export type ChangementDisponibilite = "suspension" | "reactivation";

/** Action demandée sur une valeur depuis la liste : chacune s'ouvre dans sa propre modale. */
export type ActionValeur = "modification" | "retrait" | ChangementDisponibilite;

/** État affiché d'une valeur, en texte (jamais par la seule couleur). */
export type EtatValeur = "enVigueur" | "suspendue" | "horsVigueur";

/** Une valeur se retire une seule fois. */
export function peutEtreRetiree(valeur: ValeurCatalogue): boolean {
  return valeur.effetAu === null;
}

/** Une valeur retirée ne se suspend ni ne se réactive ; sinon, l'action proposée dépend de son état. */
export function changementPossible(valeur: ValeurCatalogue): ChangementDisponibilite | null {
  if (valeur.effetAu !== null) return null;
  return valeur.estSuspendue ? "reactivation" : "suspension";
}

/** Une valeur retirée est « hors vigueur » ; sinon, une valeur suspendue l'est avant d'être hors période. */
export function etatValeur(valeur: ValeurCatalogue): EtatValeur {
  if (valeur.estEnVigueur) return "enVigueur";
  return valeur.estSuspendue && valeur.effetAu === null ? "suspendue" : "horsVigueur";
}
