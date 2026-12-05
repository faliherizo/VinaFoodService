import type {
  Composante, DenreeProposee, LigneEtape, LigneIngredient, LigneSubstitut, LigneUstensile, SaisieBrouillon, SaisieIngredient,
  SaisieUstensile, VersionRecette,
} from "../modele/Recette";

/** Fabrique de clés de ligne, injectée : le domaine ne tire aucun identifiant lui-même. */
export type FabriqueCle = () => string;

/** Lignes après déplacement d'un rang vers le haut (-1) ou le bas (+1) ; un déplacement hors des bornes ne change rien. */
export function deplacer<T>(lignes: readonly T[], rang: number, decalage: -1 | 1): readonly T[] {
  const cible = rang + decalage;
  const deplacee = lignes[rang];
  const voisine = lignes[cible];
  if (deplacee === undefined || voisine === undefined) return lignes;
  return lignes.map((ligne, position) => (position === rang ? voisine : position === cible ? deplacee : ligne));
}

export function remplacer<T>(lignes: readonly T[], rang: number, ligne: T): readonly T[] {
  return lignes.map((courante, position) => (position === rang ? ligne : courante));
}

export function retirer<T>(lignes: readonly T[], rang: number): readonly T[] {
  return lignes.filter((_ligne, position) => position !== rang);
}

/**
 * Denrée choisie pour un ingrédient ou un substitut : ses unités convertibles deviennent les seules proposées ; l'unité saisie est
 * gardée si elle reste admise.
 */
export function choisirDenree<L extends LigneSubstitut>(ligne: L, denree: DenreeProposee): L {
  const uniteId = denree.unites.includes(ligne.uniteId) ? ligne.uniteId : denree.unitePrincipaleId;
  return { ...ligne, denree: { id: denree.id, code: denree.code, nom: denree.nom }, unites: denree.unites, uniteId };
}

/** Nombre lu, réécrit pour la saisie avec le séparateur décimal de la langue ; absent : vide. */
export function nombreSaisi(valeur: number | null, langue: string): string {
  if (valeur === null) return "";
  const texte = String(valeur);
  return langue.startsWith("fr") ? texte.replace(".", ",") : texte;
}

export function ligneIngredientVide(cle: string): LigneIngredient {
  return { ...ligneSubstitutVide(cle), precision: "", substituts: [] };
}

export function ligneSubstitutVide(cle: string): LigneSubstitut {
  return { cle, denree: null, unites: null, quantite: "", uniteId: "" };
}

/**
 * Substituts repris d'une composante lue (EF-02) : ses choix autres que la denrée prévue, avec leur quantité de base. Une denrée qui
 * a quitté le catalogue garde son identifiant, sans nom ni code : l'écran la dit retirée.
 */
function lignesSubstituts(composantes: readonly Composante[], langue: string, cle: FabriqueCle): readonly LigneSubstitut[] {
  return composantes.filter((composante) => !composante.estPrevue).map((composante) => ({ cle: cle(),
    denree: { id: composante.denreeId, code: composante.code ?? "", nom: composante.nom ?? "" },
    unites: null, quantite: nombreSaisi(composante.quantite.valeur, langue), uniteId: composante.quantite.uniteId }));
}

export function ligneUstensileVide(cle: string): LigneUstensile {
  return { cle, ustensileId: "", nombre: "1" };
}

/** Lignes reprises de la version lue ; leurs unités convertibles restent à lire au catalogue. */
export function lignesIngredients(version: VersionRecette, langue: string, cle: FabriqueCle): readonly LigneIngredient[] {
  return version.ingredients.map((ingredient) => ({ cle: cle(), denree: { id: ingredient.denreeId, code: ingredient.code, nom: ingredient.nom },
    unites: null, quantite: nombreSaisi(ingredient.quantite, langue), uniteId: ingredient.uniteId, precision: ingredient.precision ?? "",
    substituts: lignesSubstituts(ingredient.composantes, langue, cle) }));
}

export function lignesEtapes(version: VersionRecette, cle: FabriqueCle): readonly LigneEtape[] {
  return version.etapes.map((texte) => ({ cle: cle(), texte }));
}

export function lignesUstensiles(version: VersionRecette, cle: FabriqueCle): readonly LigneUstensile[] {
  return version.ustensiles.map((ustensile) => ({ cle: cle(), ustensileId: ustensile.ustensileId, nombre: String(ustensile.nombre) }));
}

/** Champs simples du brouillon (hors listes), tels que saisis. */
export type ChampsSimples = Omit<SaisieBrouillon, "ingredients" | "etapes" | "ustensiles">;

export const NOMS_CHAMPS_SIMPLES: readonly (keyof ChampsSimples)[] = ["portionsBase", "portion", "portionUniteId",
  "pertePreparation", "perteCuisson", "modeCuissonId", "tempsPreparation", "tempsCuisson", "temperatureCuisson", "consigneMaintien",
  "temperatureMaintien", "dureeMaintien"];

/** Champs simples préremplis depuis la version lue. */
export function champsInitiaux(version: VersionRecette, langue: string): ChampsSimples {
  const nombre = (valeur: number | null) => nombreSaisi(valeur, langue);
  return { portionsBase: String(version.portionsBase), portion: nombre(version.portion?.valeur ?? null),
    portionUniteId: version.portion?.uniteId ?? "", pertePreparation: nombre(version.pertePreparation),
    perteCuisson: nombre(version.perteCuisson), modeCuissonId: version.modeCuissonId ?? "", tempsPreparation: nombre(version.tempsPreparation),
    tempsCuisson: nombre(version.tempsCuisson), temperatureCuisson: nombre(version.temperatureCuisson),
    consigneMaintien: version.consigneMaintien ?? "", temperatureMaintien: nombre(version.temperatureMaintien),
    dureeMaintien: nombre(version.dureeMaintien) };
}

/** Champs simples lus du formulaire soumis, par leur nom. */
export function champsLus(lire: (nom: keyof ChampsSimples) => string): ChampsSimples {
  return Object.fromEntries(NOMS_CHAMPS_SIMPLES.map((nom) => [nom, lire(nom)])) as unknown as ChampsSimples;
}

export function saisieIngredients(lignes: readonly LigneIngredient[]): readonly SaisieIngredient[] {
  return lignes.map((ligne) => ({ denreeId: ligne.denree?.id ?? "", quantite: ligne.quantite, uniteId: ligne.uniteId,
    precision: ligne.precision, substituts: ligne.substituts.map((substitut) => ({ denreeId: substitut.denree?.id ?? "",
      quantite: substitut.quantite, uniteId: substitut.uniteId })) }));
}

export function saisieUstensiles(lignes: readonly LigneUstensile[]): readonly SaisieUstensile[] {
  return lignes.map((ligne) => ({ ustensileId: ligne.ustensileId, nombre: ligne.nombre }));
}
