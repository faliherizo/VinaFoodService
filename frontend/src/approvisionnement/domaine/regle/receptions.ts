import {
  ECARTS_LIVRAISON, ETAPES_RECEPTION, ETATS_RECEPTION, type ArticleReception, type EcartLivraison, type EtapeReception, type EtatReception,
  type Reception,
} from "../modele/Reception";

/** État reçu du serveur ; un code inconnu devient « INCONNU » (jamais modifiable). */
export function etatReception(code: string | null | undefined): EtatReception {
  return ETATS_RECEPTION.find((etat) => etat === code) ?? "INCONNU";
}

export function ecartLivraison(code: string | null | undefined): EcartLivraison {
  return ECARTS_LIVRAISON.find((ecart) => ecart === code) ?? "INCONNU";
}

/** Seule une réception en cours se constate et s'atteste ; attestée, elle est figée (ADR 0130). */
export function estEnCours(reception: Reception): boolean {
  return reception.etat === "EN_COURS";
}

/** Étape où reprendre : le bon tant que la réception n'est pas commencée, le récapitulatif une fois attestée. */
export function etapeDeReprise(reception: Reception): EtapeReception {
  if (reception.etat === "ATTESTEE") return "attestation";
  if (reception.etat === "EN_COURS") return estToutConstate(reception) ? "attestation" : "articles";
  return "bon";
}

export function articlesConstates(reception: Reception): number {
  return reception.articles.filter((article) => article.constat !== null).length;
}

/** L'attestation exige un constat de chaque article commandé, même d'une quantité livrée de 0. */
export function estToutConstate(reception: Reception): boolean {
  return articlesConstates(reception) === reception.articles.length;
}

/** Articles constatés manquants ou en trop par rapport au bon de commande (écart global annoncé à l'étape du bon). */
export function ecartsGlobaux(reception: Reception): { readonly manquants: number; readonly enTrop: number } {
  const ecarts = reception.articles.map((article) => article.constat?.ecart);
  return { manquants: ecarts.filter((ecart) => ecart === "MANQUANT").length, enTrop: ecarts.filter((ecart) => ecart === "EN_TROP").length };
}

/** Bon reçu au commencement : numéro, jour et auteur ; `null` si l'un manque (état inconnu), pour ne rien afficher d'incomplet. */
export function bonRecu(reception: Reception): { readonly numero: string; readonly livreeLe: string; readonly par: string } | null {
  const { numeroBonLivraison: numero, livreeLe, commencee } = reception;
  if (numero === null || livreeLe === null || commencee === null) return null;
  return { numero, livreeLe, par: commencee.par };
}

/** Articles dont une quantité est retournée au fournisseur. */
export function articlesRetournes(reception: Reception): readonly ArticleReception[] {
  return reception.articles.filter((article) => (article.constat?.quantiteRetournee ?? 0) > 0);
}

/**
 * Prix saisi par unité de commande : virgule ou point décimal, strictement positif, au plus 999 999 $ et 4 décimales ; `null` si la
 * saisie ne respecte pas ces règles.
 */
export function prixSaisi(texte: string): number | null {
  const normalise = texte.trim().replace(",", ".");
  if (!/^\d{1,6}(\.\d{1,4})?$/.test(normalise)) return null;
  const prix = Number(normalise);
  return prix > 0 ? prix : null;
}

/** Étape voisine dans le parcours ; la première et la dernière restent en place (le bouton est alors désactivé). */
export function etapeVoisine(etape: EtapeReception, decalage: -1 | 1): EtapeReception {
  return ETAPES_RECEPTION[ETAPES_RECEPTION.indexOf(etape) + decalage] ?? etape;
}
