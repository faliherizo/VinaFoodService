import {
  ECARTS_AVIS, ECARTS_LIVRAISON, ETAPES_RECEPTION, ETATS_RECEPTION, type ArticleReception, type AvisReception, type ConstatAvis,
  type EcartAvis, type EcartLivraison, type EtapeReception, type EtatReception, type PropositionAvis, type Reception,
} from "../modele/Reception";

/** État reçu du serveur ; un code inconnu devient « INCONNU » (jamais modifiable). */
export function etatReception(code: string | null | undefined): EtatReception {
  return ETATS_RECEPTION.find((etat) => etat === code) ?? "INCONNU";
}

export function ecartLivraison(code: string | null | undefined): EcartLivraison {
  return ECARTS_LIVRAISON.find((ecart) => ecart === code) ?? "INCONNU";
}

export function ecartAvis(code: string | null | undefined): EcartAvis {
  return ECARTS_AVIS.find((ecart) => ecart === code) ?? "INCONNU";
}

/** Constat de l'avis qui porte sur l'article commandé (même code produit) ; `null` si l'avis n'en dit rien. */
function constatDeLArticle(avis: AvisReception, article: ArticleReception): ConstatAvis | null {
  return avis.constats.find((constat) => constat.commandee?.codeProduit === article.codeProduit) ?? null;
}

/**
 * Proposition de l'avis pour un article (VF-53, ADR 0158) : la quantité annoncée (zéro si l'article manque), le lot et la péremption
 * annoncés et, pour une substitution, le code de l'article livré à la place ; `null` sans avis, ou si l'avis ne nomme pas l'article.
 */
export function propositionAvis(avis: AvisReception | null, article: ArticleReception): PropositionAvis | null {
  if (avis === null) return null;
  const constat = constatDeLArticle(avis, article);
  if (constat === null) return null;
  return proposee(avis.numero, constat);
}

/** Un article manquant n'a pas de ligne annoncée : la proposition est alors une livraison de zéro, sans lot ni péremption. */
function proposee(numeroAvis: string, constat: ConstatAvis): PropositionAvis {
  const annoncee = constat.annoncee;
  if (annoncee === null) return { numeroAvis, type: constat.type, quantiteLivree: 0, lot: null, peremptionLe: null, codeSubstitut: null };
  return { numeroAvis, type: constat.type, quantiteLivree: annoncee.quantite, lot: annoncee.lot, peremptionLe: annoncee.peremptionLe,
    codeSubstitut: constat.type === "SUBSTITUTION" ? annoncee.codeProduit : null };
}

/** Lignes que l'avis annonce sans qu'elles soient commandées : signalées, jamais ajoutées à la réception. */
export function annoncesNonCommandees(avis: AvisReception): readonly ConstatAvis[] {
  return avis.constats.filter((constat) => constat.type === "NON_COMMANDE");
}

/** Nombre de constats de l'avis qui ne sont pas conformes à la commande. */
export function ecartsAvis(avis: AvisReception): number {
  return avis.constats.filter((constat) => constat.type !== "CONFORME").length;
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
