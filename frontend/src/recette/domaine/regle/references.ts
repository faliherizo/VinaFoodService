import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { AllergeneRecette, PresenceAllergene, Reference } from "../modele/Recette";

/** Libellé d'une valeur citée, dans la langue de l'interface ; à défaut (valeur absente de la liste lue) son identifiant. */
export function libelleReference(references: readonly Reference[], id: string, langue: string): string {
  const reference = references.find((candidate) => candidate.id === id);
  return reference === undefined ? id : libelleTraduit(reference.libelles, langue, reference.code);
}

export interface OptionReference {
  readonly valeur: string;
  readonly libelle: string;
}

/** Options d'une liste de choix : valeurs en vigueur, plus celles déjà choisies (une valeur retirée portée par la saisie reste admise). */
export function optionsReferences(references: readonly Reference[], langue: string, choisies: readonly string[] = [])
  : readonly OptionReference[] {
  return references.filter((reference) => reference.estEnVigueur || choisies.includes(reference.id))
    .map((reference) => ({ valeur: reference.id, libelle: libelleTraduit(reference.libelles, langue, reference.code) }));
}

/** Options limitées à des identifiants admis (unités qu'une denrée sait convertir), dans l'ordre du référentiel. */
export function optionsParmi(references: readonly Reference[], admis: readonly string[], langue: string): readonly OptionReference[] {
  const connues = references.filter((reference) => admis.includes(reference.id))
    .map((reference) => ({ valeur: reference.id, libelle: libelleTraduit(reference.libelles, langue, reference.code) }));
  const inconnues = admis.filter((id) => !references.some((reference) => reference.id === id)).map((id) => ({ valeur: id, libelle: id }));
  return [...connues, ...inconnues];
}

/** Allergènes d'une présence donnée, par leur libellé. */
export function allergenesDe(allergenes: readonly AllergeneRecette[], presence: PresenceAllergene, references: readonly Reference[],
  langue: string): readonly string[] {
  return allergenes.filter((allergene) => allergene.presence === presence)
    .map((allergene) => libelleReference(references, allergene.allergeneId, langue));
}
