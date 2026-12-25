import type { Libelles } from "../../../commun/domaine/modele/Libelles";
import type { RepasCompose, ValidationCycle } from "./Composition";

/**
 * États d'un cycle (machine d'états du domaine, ADR 0120) ; seuls le brouillon et le cycle retourné se modifient. Un cycle approuvé
 * est « remplacé » quand sa nouvelle version est approuvée à son tour (VF-90, ADR 0205) : il reste consultable.
 */
export type EtatCycle = "BROUILLON" | "EN_VALIDATION" | "APPROUVE" | "RETOURNE" | "REMPLACE";

/** Cycle de menus d'un site, tel que listé. */
export interface CycleResume {
  readonly id: string;
  readonly siteId: string;
  readonly nom: string;
  readonly dureeJours: number;
  readonly debut: string;
  readonly etat: EtatCycle;
}

/** Journée thématique prévue un jour du cycle (1 à la durée). */
export interface JourneeException {
  readonly jour: number;
  readonly journeeThematiqueId: string;
}

/**
 * Place du cycle dans la suite de ses versions (VF-90) : numéro (1 pour un cycle créé), version précédente et qui l'a dérivée
 * (sujet et nom affiché, `null` sans compte), et la nouvelle version qui le suit, s'il en a une.
 */
export interface LigneeCycle {
  readonly numero: number;
  readonly precedenteId: string | null;
  readonly creeePar: string | null;
  readonly creeeParNom: string | null;
  readonly creeeLe: string | null;
  readonly suivanteId: string | null;
}

/** Lignée d'un cycle créé : première version, sans précédente ni suivante. */
export const LIGNEE_PREMIERE: LigneeCycle = { numero: 1, precedenteId: null, creeePar: null, creeeParNom: null, creeeLe: null, suivanteId: null };

/** Cycle lu : journées d'exception, version (ADR 0040), repas composés, validation (VF-08) et lignée des versions (VF-90). */
export interface Cycle extends CycleResume {
  readonly exceptions: readonly JourneeException[];
  readonly version: number;
  readonly repas: readonly RepasCompose[];
  readonly validation: ValidationCycle;
  readonly lignee: LigneeCycle;
}

/** Valeur du catalogue que le tenant a désigné pour les journées thématiques ; seules celles en vigueur se prévoient. */
export interface JourneeThematique {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly estEnVigueur: boolean;
}

/** Cédule en vigueur sur le site au premier jour du cycle, prise en compte par le calage. */
export interface RotationCalage {
  readonly contingentId: string;
  readonly nom: string;
  readonly joursPresents: number;
  readonly joursAbsents: number;
}

/** Durée proposée et ses facteurs (ADR 0104) ; `null` : aucune cédule sur le site à cette date. */
export interface Calage {
  readonly sejourLePlusLong: number | null;
  readonly dureeProposee: number | null;
  readonly rotations: readonly RotationCalage[];
}

export interface ContingentPresent {
  readonly id: string;
  readonly nom: string;
  readonly effectif: number;
}

/** Un jour du calendrier : jour du cycle (`null` avant le premier jour), journée d'exception, contingents présents. */
export interface JourCalendrier {
  readonly date: string;
  readonly jourCycle: number | null;
  readonly journeeThematiqueId: string | null;
  readonly contingents: readonly ContingentPresent[];
  readonly effectifPrevu: number;
}

/** Site du tenant, tel que lu pour planifier un cycle. */
export interface Site {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly estActif: boolean;
}

/** Page d'une liste paginée côté serveur. */
export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
}

/** Saisie d'un cycle ; la durée reste un texte jusqu'à l'envoi (le serveur juge le calage). */
export interface NouveauCycle {
  readonly siteId: string;
  readonly nom: string;
  readonly debut: string;
  readonly dureeJours: string;
}

/** Site par son code et son nom, à défaut son identifiant (site hors de la liste lue). */
export function nomDuSite(sites: readonly Site[], siteId: string): string {
  const site = sites.find((candidat) => candidat.id === siteId);
  return site === undefined ? siteId : `${site.code} — ${site.nom}`;
}

/** Seul un cycle approuvé, sans nouvelle version déjà créée, en reçoit une (VF-90). */
export function recoitUneNouvelleVersion(cycle: Pick<Cycle, "etat" | "lignee">): boolean {
  return cycle.etat === "APPROUVE" && cycle.lignee.suivanteId === null;
}

/** Seuls le brouillon et le cycle retourné acceptent des journées d'exception et des menus. */
export function estModifiable(cycle: Pick<CycleResume, "etat">): boolean {
  return cycle.etat === "BROUILLON" || cycle.etat === "RETOURNE";
}
