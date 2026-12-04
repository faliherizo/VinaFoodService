import type { EtatListe, Fournisseur, ListePrix, References, ResumeQuarantaine, Site } from "../modele/Tarification";

/** Montant en devise du tenant, de 2 à 4 décimales selon la langue (« 113,90 », « 89.5 » → « 89.50 »). */
export function formaterMontant(montant: number, langue: string): string {
  return new Intl.NumberFormat(langue, { minimumFractionDigits: 2, maximumFractionDigits: 4 }).format(montant);
}

/** Variation toujours écrite avec son signe, jamais portée par la seule couleur (« +27,3 % », « -4 % »). */
export function formaterVariation(variation: number, langue: string): string {
  return new Intl.NumberFormat(langue, { style: "percent", signDisplay: "exceptZero", maximumFractionDigits: 1 })
    .format(variation / 100);
}

/** Pourcentage sans signe (seuil, tolérance). */
export function formaterPourcentage(valeur: number, langue: string): string {
  return new Intl.NumberFormat(langue, { style: "percent", maximumFractionDigits: 2 }).format(valeur / 100);
}

/** Nom du fournisseur, ou son identifiant s'il n'est plus parmi les références. */
export function nomFournisseur(references: References, id: string): string {
  return references.fournisseurs.find((fournisseur) => fournisseur.id === id)?.nom ?? id;
}

/** Nom du site, ou son identifiant s'il n'est plus parmi les références. */
export function nomSite(references: References, id: string): string {
  return references.sites.find((site) => site.id === id)?.nom ?? id;
}

export function libelleFournisseur(fournisseur: Fournisseur): string {
  return `${fournisseur.code} — ${fournisseur.nom}`;
}

export function libelleSite(site: Site): string {
  return `${site.code} — ${site.nom}`;
}

/** Éléments à examiner : les lignes en quarantaine et les listes rejetées (chacune un rapport à lire). */
export function aExaminer(resume: ResumeQuarantaine): number {
  return resume.lignesEnQuarantaine + resume.listesRejetees;
}

/** État affiché d'une liste : une liste appliquée qui a une fin de vigueur est « remplacée » par une liste plus récente. */
export function etatAffiche(liste: ListePrix): EtatListe | "REMPLACEE" {
  return liste.etat === "APPLIQUEE" && liste.finVigueur !== null ? "REMPLACEE" : liste.etat;
}
