import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** États d'un cycle (machine d'états du domaine) ; seul le brouillon se modifie. */
export type EtatCycle = "BROUILLON" | "VALIDE" | "PUBLIE";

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

export interface Cycle extends CycleResume {
  readonly exceptions: readonly JourneeException[];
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

/** Seul un brouillon accepte des journées d'exception. */
export function estModifiable(cycle: Pick<CycleResume, "etat">): boolean {
  return cycle.etat === "BROUILLON";
}
