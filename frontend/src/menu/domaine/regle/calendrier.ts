import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { JourneeThematique } from "../modele/Cycle";

const MS_PAR_JOUR = 86_400_000;

/** Libellé traduit d'une journée thématique, à défaut son identifiant (valeur absente du catalogue désigné). */
export function libelleJournee(journees: readonly JourneeThematique[], id: string, langue: string): string {
  const journee = journees.find((candidate) => candidate.id === id);
  return journee === undefined ? id : libelleTraduit(journee.libelles, langue, journee.code);
}

/** Nombre de jours affichés par le calendrier d'un cycle (le serveur accepte de 1 à 62). */
export const JOURS_AFFICHES = 28;

/** Date ISO (`AAAA-MM-JJ`) décalée de `jours`, calculée en UTC (aucun effet d'heure avancée). */
export function decalerDate(date: string, jours: number): string {
  return new Date(Date.parse(`${date}T00:00:00Z`) + jours * MS_PAR_JOUR).toISOString().slice(0, 10);
}

/** Jours du cycle proposés pour une journée d'exception : 1 à la durée. */
export function joursDuCycle(dureeJours: number): readonly number[] {
  return Array.from({ length: Math.max(dureeJours, 0) }, (_valeur, rang) => rang + 1);
}
