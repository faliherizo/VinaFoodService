import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { AllergeneDenree, Fournisseur, Reference } from "../modele/Denree";

/** Libellé d'une valeur citée, dans la langue de l'interface ; à défaut (valeur absente de la liste lue) son identifiant. */
export function libelleReference(references: readonly Reference[], id: string, langue: string): string {
  const reference = references.find((candidate) => candidate.id === id);
  return reference === undefined ? id : libelleTraduit(reference.libelles, langue, reference.code);
}

/** Valeurs en vigueur, plus celle déjà choisie si elle a été retirée depuis (la saisie ne la perd pas). */
export function choixPossibles(references: readonly Reference[], choisies: readonly string[]): readonly Reference[] {
  return references.filter((reference) => reference.estEnVigueur || choisies.includes(reference.id));
}

/** Options d'une liste de choix : valeurs en vigueur, plus celles déjà choisies (une valeur retirée n'est pas perdue). */
export function optionsReferences(references: readonly Reference[], langue: string, choisies: readonly string[] = [])
  : readonly { readonly valeur: string; readonly libelle: string }[] {
  return choixPossibles(references, choisies)
    .map((reference) => ({ valeur: reference.id, libelle: libelleTraduit(reference.libelles, langue, reference.code) }));
}

/** Fournisseur par son code et son nom, à défaut son identifiant. */
export function nomFournisseur(fournisseurs: readonly Fournisseur[], id: string): string {
  const fournisseur = fournisseurs.find((candidat) => candidat.id === id);
  return fournisseur === undefined ? id : `${fournisseur.code} — ${fournisseur.nom}`;
}

/** Allergènes d'une présence donnée, par leur libellé. */
export function allergenesDe(allergenes: readonly AllergeneDenree[], presence: AllergeneDenree["presence"], references: readonly Reference[],
  langue: string): readonly string[] {
  return allergenes.filter((allergene) => allergene.presence === presence)
    .map((allergene) => libelleReference(references, allergene.allergeneId, langue));
}
