import {
  ECARTS_AVIS, ECARTS_LIVRAISON, ETAPES_RECEPTION, ETATS_RECEPTION, MAXIMUM_PHOTOS_CONSTAT, RELIQUATS, type ArticleReception,
  type AvisReception, type ConstatAvis, type EcartAvis, type EcartLivraison, type EtapeReception, type EtatReception,
  type LieuStockage, type ProduitSubstitue, type PropositionAvis, type Reception, type Reliquat, type Substitut,
} from "../modele/Reception";

/** État reçu du serveur ; un code inconnu devient « INCONNU » (jamais modifiable). */
export function etatReception(code: string | null | undefined): EtatReception {
  return ETATS_RECEPTION.find((etat) => etat === code) ?? "INCONNU";
}

export function reliquatReception(code: string | null | undefined): Reliquat {
  return RELIQUATS.find((reliquat) => reliquat === code) ?? "INCONNU";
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

/** La réception courante est attestée et le reliquat reste attendu : la livraison suivante se reçoit, ou le reliquat se solde (VF-91). */
export function estReliquatAttendu(reception: Reception): boolean {
  return reception.etat === "ATTESTEE" && reception.reliquat === "ATTENDU";
}

/** Le bon se saisit tant que la réception n'est pas commencée, puis pour chaque livraison suivante d'un reliquat attendu. */
export function attendUnBon(reception: Reception): boolean {
  return reception.etat === "A_RECEVOIR" || estReliquatAttendu(reception);
}

/** Articles constatés dont une quantité reste à livrer (livrée sous l'attendue) : l'attestation peut garder le reliquat attendu. */
export function articlesRestants(reception: Reception): readonly ArticleReception[] {
  return reception.articles.filter((article) => (article.restante ?? 0) > 0);
}

/** Une photo se joint au dernier constat non conforme d'un article d'une réception en cours, au plus 3 par article. */
export function peutJoindrePhoto(reception: Reception, article: ArticleReception): boolean {
  return estEnCours(reception) && (article.constat?.quantiteRetournee ?? 0) > 0 && article.photos.length < MAXIMUM_PHOTOS_CONSTAT;
}

/** 5 Mio : une photo plus lourde n'est pas envoyée, le serveur la refuserait après l'avoir reçue. */
export const TAILLE_MAXIMALE_PHOTO_CONSTAT = 5 * 1024 * 1024;

/** Types proposés par le sélecteur ; le serveur lit le type dans les octets, quel que soit celui déclaré. */
export const TYPES_PHOTO_CONSTAT = "image/jpeg,image/png";

/** Codes des refus locaux d'une photo : absente, ou trop lourde (le même code que le serveur). */
export const PHOTO_CONSTAT_REQUISE = "approvisionnement.reception.photo-requise";
export const PHOTO_CONSTAT_TROP_LOURDE = "approvisionnement.reception.photo-taille-invalide";

/** Refus local d'une photo avant l'envoi ; `undefined` si elle peut partir. */
export function refusPhoto(fichier: Blob | null): string | undefined {
  if (fichier === null) return PHOTO_CONSTAT_REQUISE;
  return fichier.size > TAILLE_MAXIMALE_PHOTO_CONSTAT ? PHOTO_CONSTAT_TROP_LOURDE : undefined;
}

/** Type sous lequel envoyer la photo : PNG s'il est déclaré, sinon JPEG (le serveur juge les octets). */
export function typePhoto(fichier: Blob): string {
  return fichier.type === "image/png" ? "image/png" : "image/jpeg";
}

/** Recherche de substituts : au moins 2 caractères significatifs. */
export const RECHERCHE_SUBSTITUT_MINIMALE = 2;

export function estRechercheSubstitut(texte: string): boolean {
  return texte.trim().length >= RECHERCHE_SUBSTITUT_MINIMALE;
}

/** Motif du solde du reliquat : 1 à 500 caractères significatifs ; `null` hors de ces règles. */
export function motifSolde(texte: string): string | null {
  const motif = texte.trim();
  return motif.length >= 1 && motif.length <= 500 ? motif : null;
}

/** Substitut déjà choisi au dernier constat, repris tel qu'il a été figé (prix convenu du substitut). */
export function substitutDuProduit(produit: ProduitSubstitue | null): Substitut | null {
  if (produit === null) return null;
  return { articleId: produit.articleId, denreeId: produit.denreeId, denree: produit.denree, uniteId: produit.uniteId,
    codeProduit: produit.codeProduit, format: produit.format, facteur: produit.facteur, prix: produit.prixConvenu };
}

/** Écart du prix convenu du substitut au prix convenu de l'article commandé, par unité de commande, au cent. */
export function ecartPrixSubstitut(article: ArticleReception, substitut: Substitut): number {
  return Math.round((substitut.prix - article.prix) * 100) / 100;
}

/** Nom du lieu de stockage choisi, son code s'il n'a pas de nom ; `null` s'il n'est pas parmi les lieux lus. */
export function nomDuLieu(lieux: readonly LieuStockage[], lieuId: string): string | null {
  const lieu = lieux.find((candidat) => candidat.id === lieuId);
  if (lieu === undefined) return null;
  return lieu.nom === "" ? lieu.code : lieu.nom;
}

/** État annoncé de la réception courante : une fois attestée, celui de son reliquat attendu ou soldé (VF-91). */
export function etatAffiche(reception: Reception): EtatReception {
  if (reception.etat !== "ATTESTEE") return reception.etat;
  if (reception.reliquat === "ATTENDU") return "RELIQUAT_ATTENDU";
  return reception.reliquat === "SOLDE" ? "RELIQUAT_SOLDE" : "ATTESTEE";
}
