import type { Alerte, EcranAlerte, EtatAlerte, FiltresAlertes, GraviteAlerte, TypeAlerte } from "../modele/Alerte";

/** Types connus du client, dans l'ordre du catalogue. */
export const TYPES_ALERTE: readonly TypeAlerte[] = ["UTILISER_EN_PRIORITE", "DATE_LIMITE", "SURPLUS", "INVENTAIRE_CRITIQUE", "ECART"];
export const GRAVITES_ALERTE: readonly GraviteAlerte[] = ["CRITIQUE", "AVERTISSEMENT", "INFORMATION"];
export const ETATS_ALERTE: readonly EtatAlerte[] = ["NOUVELLE", "VUE", "TRAITEE"];

/** Alertes de la carte du tableau de bord (maquette 01). */
export const ALERTES_DE_LA_CARTE = 4;
/** Alertes par page de la liste. */
export const ALERTES_PAR_PAGE = 20;

const AUCUN_FILTRE: FiltresAlertes = { siteId: "", type: "", gravite: "", etat: "" };

function parmi<T extends string>(valeurs: readonly T[], lue: string | null): T | "" {
  return valeurs.find((valeur) => valeur === lue) ?? "";
}

export function estTypeAlerte(valeur: string): valeur is TypeAlerte {
  return TYPES_ALERTE.some((type) => type === valeur);
}

/** Filtres et page lus dans l'adresse ; une valeur inconnue est ignorée. */
export function filtresDemandes(lire: (nom: string) => string | null): { filtres: FiltresAlertes; page: number } {
  return { filtres: { siteId: lire("site") ?? "", type: parmi(TYPES_ALERTE, lire("type")), gravite: parmi(GRAVITES_ALERTE, lire("gravite")),
    etat: parmi(ETATS_ALERTE, lire("etat")) }, page: Math.max(1, Number(lire("page") ?? "1") || 1) };
}

/** Paramètres d'adresse des filtres (vides omis) et de la page (omise à la première). */
export function versAdresseAlertes(filtres: FiltresAlertes, page: number): Record<string, string> {
  const valeurs: Record<string, string> = { site: filtres.siteId, type: filtres.type, gravite: filtres.gravite, etat: filtres.etat,
    page: page > 1 ? String(page) : "" };
  return Object.fromEntries(Object.entries(valeurs).filter(([, valeur]) => valeur !== ""));
}

export function sansFiltre(): FiltresAlertes {
  return AUCUN_FILTRE;
}

const ECRANS: Readonly<Record<EcranAlerte, (site: string) => string>> = {
  LOTS: (site) => `/site/inventaire?site=${site}`,
  INVENTAIRE: (site) => `/site/inventaire?site=${site}`,
  REGISTRE_CONGELATION: (site) => `/site/registres?registre=congelation&siteId=${site}`,
  REGISTRE_SURPLUS: (site) => `/site/registres?registre=surplus&siteId=${site}`,
  RAPPORTS_PERTES: (site) => `/site/registres?registre=pertes&siteId=${site}`,
};

/** Écran où agir sur l'objet d'une alerte, au site de l'alerte. */
export function cheminAlerte(alerte: Alerte): string {
  return ECRANS[alerte.ecran](encodeURIComponent(alerte.siteId));
}

/** Une alerte nouvelle ou vue reste active ; traitée, elle sort de la liste par défaut. */
export function estActive(alerte: Alerte): boolean {
  return alerte.etat !== "TRAITEE";
}

/** Texte saisi converti en nombre ; vide ou illisible : nul (le serveur refuse alors le champ). */
export function versNombre(texte: string): number | null {
  const nettoye = texte.trim().replace(",", ".");
  if (nettoye === "") return null;
  const nombre = Number(nettoye);
  return Number.isFinite(nombre) ? nombre : null;
}

const DATE_CIVILE = /^\d{4}-\d{2}-\d{2}$/;

/** Forme d'une valeur de facteur, pour l'écrire selon la langue : date civile, nombre, ou texte tel quel (code d'unité…). */
export function formeValeur(valeur: string): "date" | "nombre" | "texte" {
  if (DATE_CIVILE.test(valeur)) return "date";
  return valeur.trim() !== "" && Number.isFinite(Number(valeur)) ? "nombre" : "texte";
}
