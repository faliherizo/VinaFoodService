import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { JourneeProduction, LigneProduction, Reference, SaisieLigneProduction } from "../modele/Production";

const MS_PAR_JOUR = 86_400_000;
const CENT = 100;

/** Registres de l'écran « Registres du site », dans l'ordre des onglets ; la congélation appartient à VF-12. */
export const REGISTRES = ["congelation", "surplus", "pertes"] as const;
export type Registre = (typeof REGISTRES)[number];

/** Natures d'objet d'une perte : invariants du domaine, libellés traduits. */
export const NATURES_OBJET = ["METS", "DENREE"] as const;

/** Date ISO (`AAAA-MM-JJ`) décalée de `jours`, calculée en UTC (aucun effet d'heure avancée). */
export function decalerJour(date: string, jours: number): string {
  return new Date(Date.parse(`${date}T00:00:00Z`) + jours * MS_PAR_JOUR).toISOString().slice(0, 10);
}

/** Jour civil local d'un instant, au format ISO. */
export function jourCivil(instant: Date): string {
  const mois = String(instant.getMonth() + 1).padStart(2, "0");
  const jour = String(instant.getDate()).padStart(2, "0");
  return `${String(instant.getFullYear())}-${mois}-${jour}`;
}

/** Registre demandé dans l'adresse ; le surplus par défaut, et pour la congélation quand l'écran ne l'offre pas. */
export function registreDemande(valeur: string | null, congelationOfferte = false): Registre {
  if (valeur === "congelation" && congelationOfferte) return "congelation";
  return valeur === "pertes" ? "pertes" : "surplus";
}

/** Valeurs proposées à la saisie : seules celles en vigueur. */
export function enVigueur(references: readonly Reference[]): readonly Reference[] {
  return references.filter((reference) => reference.estEnVigueur);
}

/** Libellé traduit d'une valeur, à défaut son identifiant (valeur absente des catalogues désignés). */
export function libelleReference(references: readonly Reference[], id: string | null, langue: string): string {
  if (id === null) return "";
  const reference = references.find((candidate) => candidate.id === id);
  return reference === undefined ? id : libelleTraduit(reference.libelles, langue, reference.code);
}

function nombre(saisie: string): number | null {
  if (saisie.trim() === "") return null;
  const valeur = Number(saisie.replace(",", "."));
  return Number.isFinite(valeur) ? valeur : null;
}

/** Écart produit / planifié en % (arrondi à l'unité) ; nul tant que l'une des deux quantités manque. */
export function ecartPourcentage(planifiee: number | null, produite: number | null): number | null {
  if (planifiee === null || produite === null) return null;
  if (planifiee === 0) return produite === 0 ? 0 : null;
  return Math.round(((produite - planifiee) / planifiee) * CENT);
}

/**
 * Le motif est-il exigé ? Écart au-delà du seuil du tenant, ou production sans planification. Le client l'annonce dès la
 * saisie ; le serveur reste juge.
 */
export function motifExige(ligne: Pick<SaisieLigneProduction, "planifiee" | "produite">, seuil: number): boolean {
  const planifiee = nombre(ligne.planifiee);
  const produite = nombre(ligne.produite);
  if (planifiee === null || produite === null) return false;
  if (planifiee === 0) return produite > 0;
  return (Math.abs(produite - planifiee) / planifiee) * CENT > seuil;
}

/** Une ligne enregistrée dont l'écart dépasse le seuil est « ajustée ». */
export function estAjustee(ligne: LigneProduction, seuil: number): boolean {
  return ligne.ecartPourcentage !== null && Math.abs(ligne.ecartPourcentage) > seuil;
}

/** Saisie de départ d'une ligne enregistrée (les quantités absentes restent vides). */
export function versSaisie(ligne: LigneProduction): SaisieLigneProduction {
  return { recetteId: ligne.recetteId, nomMets: ligne.nomMets, planifiee: String(ligne.planifiee),
    produite: ligne.produite === null ? "" : String(ligne.produite), servie: ligne.servie === null ? "" : String(ligne.servie),
    motifEcart: ligne.motifEcart ?? "" };
}

/** Lignes enregistrées d'un repas. */
export function lignesDuRepas(journee: JourneeProduction, typeRepasId: string): readonly LigneProduction[] {
  return journee.productions.filter((ligne) => ligne.typeRepasId === typeRepasId);
}

/**
 * Portions produites d'un mets enregistrées ce jour-là (EF-63) : au repas donné, sinon tous repas confondus ; nul si aucune
 * production n'est enregistrée.
 */
export function produiteDuMets(journee: JourneeProduction, recetteId: string, typeRepasId: string): number | null {
  const quantites = journee.productions.flatMap((ligne) => (ligne.recetteId === recetteId && ligne.produite !== null
    && (typeRepasId === "" || ligne.typeRepasId === typeRepasId) ? [ligne.produite] : []));
  if (quantites.length === 0) return null;
  return quantites.reduce((total, quantite) => total + quantite, 0);
}

/** Date limite par défaut d'un surplus : le jour plus la durée de conservation du tenant. */
export function limiteParDefaut(jour: string, dureeJours: number): string {
  return decalerJour(jour, dureeJours);
}

/** Heure locale d'un instant (« 13:42 »). */
export function heureLocale(instant: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { hour: "2-digit", minute: "2-digit" }).format(new Date(instant));
}

/** Montant en dollars selon la langue. */
export function montant(valeur: number, langue: string): string {
  return new Intl.NumberFormat(langue, { style: "currency", currency: "CAD" }).format(valeur);
}
