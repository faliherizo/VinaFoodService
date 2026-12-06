import type { Periodicite } from "../modele/Rapport";
import type { ChoixTableau, IndicateurTableau, ProfilTableau, TableauDeBordPilotage } from "../modele/TableauDeBord";

/** Profils connus du client, du plus proche du terrain au plus consolidé. */
export const PROFILS: readonly ProfilTableau[] = ["TERRAIN", "GESTIONNAIRE", "DIRECTION", "ORGANISATION"];

const PERIODICITES: Readonly<Record<ProfilTableau, Periodicite>> = {
  TERRAIN: "QUOTIDIENNE", GESTIONNAIRE: "HEBDOMADAIRE", DIRECTION: "MENSUELLE", ORGANISATION: "MENSUELLE",
};

const CENT = 100;

export function estProfil(valeur: string | null): valeur is ProfilTableau {
  return PROFILS.some((profil) => profil === valeur);
}

/** Périodicité de la période d'un profil (pour l'écrire en toutes lettres). */
export function periodiciteDuProfil(profil: ProfilTableau): Periodicite {
  return PERIODICITES[profil];
}

/** Profil et site lus dans l'adresse ; un profil inconnu est ignoré (le serveur choisit). */
export function choixDemande(lire: (nom: string) => string | null): ChoixTableau {
  const profil = lire("profil");
  const siteId = lire("site");
  return { profil: estProfil(profil) ? profil : null, siteId: siteId === null || siteId === "" ? null : siteId };
}

/** Paramètres d'adresse d'un choix. */
export function versAdresse(choix: ChoixTableau): Record<string, string> {
  return { ...(choix.profil === null ? {} : { profil: choix.profil }), ...(choix.siteId === null ? {} : { site: choix.siteId }) };
}

/** Écart relatif à la valeur comparée, en pour cent ; nul si l'une manque ou si la comparée vaut zéro. */
export function ecartRelatif(indicateur: IndicateurTableau): number | null {
  if (indicateur.valeur === null || indicateur.valeurComparee === null || indicateur.valeurComparee === 0) return null;
  return (indicateur.valeur - indicateur.valeurComparee) * CENT / indicateur.valeurComparee;
}

/** Ligne du tableau « par site » : le site et la valeur de chaque indicateur disponible (nulle s'il ne le compte pas). */
export interface LigneSite {
  readonly siteId: string;
  readonly nom: string;
  readonly cellules: readonly CelluleSite[];
}

/** Valeur d'un indicateur pour un site ; `null` : l'indicateur ne compte pas ce site. */
export interface CelluleSite {
  readonly indicateur: IndicateurTableau;
  readonly valeur: number | null;
}

/** Indicateurs disponibles qui ventilent leur valeur par site, et une ligne par site du tableau qui en a au moins une. */
export function ventilation(tableau: TableauDeBordPilotage): { colonnes: readonly IndicateurTableau[]; lignes: readonly LigneSite[] } {
  const colonnes = tableau.indicateurs.filter((indicateur) => indicateur.disponible && indicateur.parSite.length > 0);
  const lignes = tableau.sites.map((site) => ({ siteId: site.id, nom: site.nom, cellules: colonnes.map((indicateur) =>
    ({ indicateur, valeur: indicateur.parSite.find((valeur) => valeur.siteId === site.id)?.valeur ?? null })) }))
    .filter((ligne) => ligne.cellules.some((cellule) => cellule.valeur !== null));
  return { colonnes, lignes };
}
