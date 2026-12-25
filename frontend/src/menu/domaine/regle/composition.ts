import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type {
  CommentaireCellule, Controles, CoutChoix, CoutPrevisionnel, Facteur, GabaritMets, ReferenceMenu, ReferencesMenu, Regle, RepasCompose,
  SaisieRegle, ValidationCycle, VarianteServie,
} from "../modele/Composition";

/** Libellé d'une valeur de référentiel ; son identifiant si elle n'est plus dans la liste lue. */
export function libelleDe(references: readonly ReferenceMenu[], id: string, langue: string): string {
  const reference = references.find((candidate) => candidate.id === id);
  return reference === undefined ? id : libelleTraduit(reference.libelles, langue, reference.code);
}

/** Facteurs dont la valeur est une famille d'aliments ou un type de plat, à nommer par son libellé (ADR 0104). */
const FACTEURS_FAMILLE = new Set(["famille", "famillePremiere", "familleSeconde"]);
const FACTEURS_TYPE_PLAT = new Set(["typePlatManquant"]);
/** Facteur de la popularité minimale dont la valeur est un pourcentage décimal publié avec un point (« 12.5 »). */
const FACTEUR_POURCENTAGE = "popularitePrevue";

/**
 * Valeur lisible d'un facteur : libellé de la famille ou du type de plat, pourcentage selon la langue, sinon la valeur publiée
 * (nombre, jour).
 */
export function valeurDuFacteur(facteur: Facteur, references: ReferencesMenu, langue: string): string {
  if (FACTEURS_FAMILLE.has(facteur.code)) return libelleDe(references.familles, facteur.valeur, langue);
  if (FACTEURS_TYPE_PLAT.has(facteur.code)) return libelleDe(references.typesPlat, facteur.valeur, langue);
  if (facteur.code === FACTEUR_POURCENTAGE) {
    return new Intl.NumberFormat(langue, { style: "percent", maximumFractionDigits: 1 }).format(Number(facteur.valeur) / 100);
  }
  return facteur.valeur;
}

/** Types de repas en lignes de la grille : ceux en vigueur, et ceux qui ne le sont plus mais servent encore un repas du cycle. */
export function typesAffiches(types: readonly ReferenceMenu[], repas: readonly RepasCompose[]): readonly ReferenceMenu[] {
  return types.filter((type) => type.estEnVigueur || repas.some((compose) => compose.typeRepasId === type.id));
}

/** Noms connus des mets servis dans le cycle, par identifiant (un mets sans version active n'a pas de nom). */
export function nomsDesMets(repas: readonly RepasCompose[]): ReadonlyMap<string, string> {
  return new Map(repas.flatMap((compose) => compose.choix).flatMap((mets) => (mets.nom === null ? [] : [[mets.id, mets.nom] as const])));
}

/** Identifiant de la cellule d'un repas dans la grille : le lien d'un contrôle y place le focus. */
export function celluleId(jour: number, typeRepasId: string): string {
  return `repas-${String(jour)}-${typeRepasId}`;
}

/** Premier jour de la fenêtre qui affiche ce jour : les fenêtres commencent aux jours 1, 1 + n, 1 + 2n… */
export function premierJourAffichant(jour: number, nombre: number): number {
  return Math.floor((jour - 1) / nombre) * nombre + 1;
}

/** Saisie d'une règle : vierge (première stratégie, avertissement, active), ou celle d'une règle à modifier. */
export function saisieDe(regle: Regle | undefined, strategie: string): SaisieRegle {
  if (regle === undefined) {
    return { strategie, familles: [], accords: [], seuil: "", typesRepas: [], typesPlat: [], severite: "AVERTISSEMENT", estActive: true,
      typeSiteId: "" };
  }
  const parametres = regle.parametres;
  return { strategie: regle.strategie, familles: parametres.familles, accords: parametres.accords,
    seuil: parametres.seuil === null ? "" : String(parametres.seuil), typesRepas: parametres.typesRepas, typesPlat: parametres.typesPlat,
    severite: regle.severite, estActive: regle.estActive, typeSiteId: regle.typeSiteId ?? "" };
}

/** Choix d'un repas, au plus : la modale cesse d'en proposer au-delà. */
export const CHOIX_MAXIMUM = 8;

/** Jours affichés à la fois dans la grille : 7, puis 3 sur tablette, 1 sur téléphone (maquette 09). */
export function joursAffiches(largeur: number): number {
  if (largeur < 600) return 1;
  if (largeur < 1000) return 3;
  return 7;
}

/** Jours `premier` à `premier + nombre - 1`, bornés à la durée du cycle. */
export function fenetre(premier: number, nombre: number, duree: number): readonly number[] {
  const dernier = Math.min(duree, premier + nombre - 1);
  return Array.from({ length: Math.max(0, dernier - premier + 1) }, (_, rang) => premier + rang);
}

/** Liste où l'élément au rang `rang` a été déplacé de `pas` (−1 : monter, +1 : descendre) ; inchangée hors des bornes. */
export function deplacer<T>(liste: readonly T[], rang: number, pas: number): readonly T[] {
  const cible = rang + pas;
  if (rang < 0 || rang >= liste.length || cible < 0 || cible >= liste.length) return liste;
  const resultat = [...liste];
  const [deplace] = resultat.splice(rang, 1);
  resultat.splice(cible, 0, deplace as T);
  return resultat;
}

/** Repas composé d'un jour et d'un type de repas, s'il existe. */
export function repasDe(repas: readonly RepasCompose[], jour: number, typeRepasId: string): RepasCompose | undefined {
  return repas.find((candidat) => candidat.jour === jour && candidat.typeRepasId === typeRepasId);
}

/** Le repas est-il signalé par au moins une règle ? */
export function estNonConforme(controles: Controles | undefined, jour: number, typeRepasId: string): boolean {
  return controles?.regles.some((regle) => regle.violations.some((violation) => violation.jour === jour
    && violation.typeRepasId === typeRepasId)) === true;
}

/** Largeur à partir de laquelle la grille affiche d'office le coût de chaque plat (maquette 09). */
export const LARGEUR_COUTS_PAR_PLAT = 1680;

/** Coût d'un plat servi à un repas, tel que le coût prévisionnel le publie ; `undefined` si le repas n'est pas chiffré. */
export function coutDuChoix(cout: CoutPrevisionnel | undefined, jour: number, typeRepasId: string, recetteId: string): CoutChoix | undefined {
  return cout?.jours.find((candidat) => candidat.jour === jour)?.repas.find((repas) => repas.typeRepasId === typeRepasId)?.choix
    .find((choix) => choix.recetteId === recetteId);
}

/** Variante servie d'un mets au repas ; `undefined` : le mets est servi selon sa composition prévue. */
export function varianteDe(repas: RepasCompose | undefined, recetteId: string): VarianteServie | undefined {
  return repas?.variantes.find((variante) => variante.recetteId === recetteId && variante.substitutions.length > 0);
}

/** Remplacement d'une composante : la denrée servie au lieu de la denrée prévue (noms connus du gabarit, sinon `null`). */
export interface Remplacement {
  readonly rang: number;
  readonly servie: string | null;
  readonly prevue: string | null;
}

/** Remplacements d'une variante, par rang ; une denrée que le gabarit ne nomme plus a un nom `null`. */
export function remplacements(variante: VarianteServie, gabarit: GabaritMets | undefined): readonly Remplacement[] {
  return variante.substitutions.map((substitution) => {
    const composante = gabarit?.composantes.find((candidate) => candidate.rang === substitution.rang);
    const denrees = composante === undefined ? [] : [composante.prevue, ...composante.substituts];
    return { rang: substitution.rang, servie: denrees.find((denree) => denree.id === substitution.denreeId)?.nom ?? null,
      prevue: composante?.prevue.nom ?? null };
  });
}

/** Variantes saisies : seules les composantes dont la denrée choisie n'est pas la denrée prévue sont gardées. */
export function variantesSaisies(choix: ReadonlyMap<string, ReadonlyMap<number, string>>, gabarits: readonly GabaritMets[]): readonly VarianteServie[] {
  return [...choix.entries()].flatMap(([recetteId, rangs]) => {
    const gabarit = gabarits.find((candidat) => candidat.recetteId === recetteId);
    const substitutions = [...rangs.entries()].filter(([rang, denreeId]) => gabarit?.composantes
      .some((composante) => composante.rang === rang && composante.prevue.id !== denreeId) ?? false)
      .sort(([a], [b]) => a - b).map(([rang, denreeId]) => ({ rang, denreeId }));
    return substitutions.length === 0 ? [] : [{ recetteId, substitutions }];
  });
}

/** Commentaire du dernier retour sur la cellule de ce repas (VF-90) ; aucun s'il n'y en a pas. */
export function commentaireDeCellule(validation: ValidationCycle, jour: number, typeRepasId: string): CommentaireCellule | undefined {
  return validation.commentaires.find((commentaire) => commentaire.jour === jour && commentaire.typeRepasId === typeRepasId);
}

/** Mets recommandés du repas que ces choix écartent (VF-90) : les écarter exige un motif. */
export function recommandesEcartes(repas: RepasCompose | undefined, choix: readonly string[]): readonly string[] {
  return (repas?.recommandes ?? []).filter((recetteId) => !choix.includes(recetteId));
}

/** Nom affiché d'une personne, à défaut son sujet (compte absent de l'annuaire). */
export function nomDeLaPersonne(sujet: string, nom: string | null): string {
  return nom ?? sujet;
}
