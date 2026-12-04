import { ETATS_RECETTE, type EtatRecette, type FiltresBottin } from "../modele/Recette";

function estEtat(valeur: string): valeur is EtatRecette {
  return (ETATS_RECETTE as readonly string[]).includes(valeur);
}

/** Filtres lus dans l'adresse (`?recherche=…&etat=…`) : un lien peut ouvrir le bottin filtré ; un état inconnu est ignoré. */
export function filtresDeParametres(lire: (cle: string) => string | null): FiltresBottin {
  const etat = lire("etat") ?? "";
  return { recherche: lire("recherche") ?? "", typePlatId: lire("typePlatId") ?? "", allergeneExcluId: lire("allergeneExcluId") ?? "",
    etat: estEtat(etat) ? etat : "" };
}

function entrees(filtres: FiltresBottin): readonly (readonly [string, string])[] {
  return [["recherche", filtres.recherche], ["typePlatId", filtres.typePlatId], ["allergeneExcluId", filtres.allergeneExcluId],
    ["etat", filtres.etat]];
}

/** Paramètres d'adresse des filtres appliqués, sans les filtres vides. */
export function parametresDeFiltres(filtres: FiltresBottin): Readonly<Record<string, string>> {
  return Object.fromEntries(entrees(filtres).filter(([, valeur]) => valeur.trim() !== ""));
}

export function nombreDeFiltres(filtres: FiltresBottin): number {
  return entrees(filtres).filter(([, valeur]) => valeur.trim() !== "").length;
}
