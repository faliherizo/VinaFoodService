import type { Substitutions, VersionRecette } from "../modele/Recette";

/** Au plus 10 substituts par composante (EF-02) : le serveur le vérifie aussi. */
export const SUBSTITUTS_MAX = 10;

/**
 * Choix d'une composante (EF-02) : un substitut remplace la denrée prévue de son rang ; la denrée prévue retire le rang des choix,
 * la lecture redevient alors celle de la recette.
 */
export function choisirComposante(version: VersionRecette | undefined, substitutions: Substitutions, rang: number,
                                  denreeId: string): Substitutions {
  const prevue = version?.ingredients.find((ingredient) => ingredient.rang === rang)?.composantes.find((composante) => composante.estPrevue);
  const autres = Object.fromEntries(Object.entries(substitutions).filter(([cle]) => Number(cle) !== rang));
  return prevue?.denreeId === denreeId ? autres : { ...autres, [rang]: denreeId };
}
