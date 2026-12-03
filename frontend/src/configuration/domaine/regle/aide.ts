import type { BlocAide, ComplementAide } from "../modele/Aide";

/** Blocs à afficher dans la langue de l'interface, à défaut en fr-CA ; `langue` est celle du texte affiché (attribut lang, 3.1.2). */
export function blocsAAfficher(complement: ComplementAide, langue: string): { readonly blocs: readonly BlocAide[]; readonly langue: string } {
  const traduits = complement.blocs[langue];
  if (traduits !== undefined && traduits.length > 0) return { blocs: traduits, langue };
  return { blocs: complement.blocs["fr-CA"] ?? [], langue: "fr-CA" };
}

/**
 * Lien sûr (MT-11, règle 4) : https:// avec un hôte, ou chemin interne commençant par un seul « / » ; aucune barre oblique inverse,
 * que le navigateur lit comme « / » (« /\hote » changerait d'hôte). Même règle que le serveur.
 */
export function estLienSur(adresse: string): boolean {
  return /^https:\/\/[^\s/\\]+(\/[^\s\\]*)?$/.test(adresse) || /^\/(?![/\\])[^\s\\]*$/.test(adresse);
}

/** Clé d'aide d'un écran : celle de la route, à défaut sa vue (MT-11, H-1). */
export function cleAide(reperes: { readonly vue: string; readonly aide?: string }): string {
  return reperes.aide ?? reperes.vue;
}

/** Liste traduite (étapes, notions) : ses textes, ou aucune si la ressource n'est pas une liste (clé absente, rendue telle quelle). */
export function textesDeListe(valeur: unknown): readonly string[] {
  return Array.isArray(valeur) ? valeur.filter((element): element is string => typeof element === "string") : [];
}
