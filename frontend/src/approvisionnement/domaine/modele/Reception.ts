import type { Acte, CommandeResume } from "./Commande";

/**
 * États d'une réception (VF-10, ADR 0130) ; la liste ajoute l'état du reliquat d'une commande partiellement reçue (VF-91, ADR 0203).
 * Un état inconnu du client est montré tel quel, jamais modifiable.
 */
export const ETATS_RECEPTION = ["A_RECEVOIR", "EN_COURS", "ATTESTEE", "RELIQUAT_ATTENDU", "RELIQUAT_SOLDE"] as const;
export type EtatReception = (typeof ETATS_RECEPTION)[number] | "INCONNU";

/** Reliquat de la réception courante (VF-91) : rien ne reste, reliquat attendu à une livraison suivante, ou soldé avec un motif. */
export const RELIQUATS = ["AUCUN", "ATTENDU", "SOLDE"] as const;
export type Reliquat = (typeof RELIQUATS)[number] | "INCONNU";

/** Au plus 3 photos de non-conformité par article et par réception (VF-91) ; le serveur le refuse de toute façon. */
export const MAXIMUM_PHOTOS_CONSTAT = 3;

/** Écart de la quantité livrée au bon de commande (EF-41). */
export const ECARTS_LIVRAISON = ["EXACT", "MANQUANT", "EN_TROP"] as const;
export type EcartLivraison = (typeof ECARTS_LIVRAISON)[number] | "INCONNU";

/** Étapes du parcours de la maquette 13 : bon de livraison, articles, retours, attestation. */
export const ETAPES_RECEPTION = ["bon", "articles", "retours", "attestation"] as const;
export type EtapeReception = (typeof ETAPES_RECEPTION)[number];

/** Filtres de la liste ; une valeur vide ne filtre pas. */
export interface FiltresReceptions {
  readonly siteId: string;
  readonly fournisseurId: string;
}

/** Commande envoyée listée avec l'état de sa réception. */
export interface ReceptionResume {
  readonly commande: CommandeResume;
  readonly etat: EtatReception;
}

/** Motif de retour du catalogue que le tenant désigne (ADR 0005). */
export interface MotifRetour {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly estEnVigueur: boolean;
}

/** Article du fournisseur livré à la place, figé au constat (VF-91) : denrée, article, conditionnement et prix convenu. */
export interface ProduitSubstitue {
  readonly denreeId: string;
  readonly denree: string;
  readonly articleId: string;
  readonly codeProduit: string;
  readonly format: string;
  readonly facteur: number;
  readonly uniteId: string;
  readonly prixConvenu: number;
}

/** Écart de prix d'une substitution et ses facteurs : par unité de commande, puis par unité principale de chaque denrée. */
export interface EcartSubstitution {
  readonly prixCommande: number;
  readonly prixSubstitut: number;
  readonly ecartPrix: number;
  readonly facteurCommande: number;
  readonly facteurSubstitut: number;
  readonly prixUnitaireCommande: number;
  readonly prixUnitaireSubstitut: number;
}

/** Produit livré à la place de l'article ; prix `null` : prix convenu ; produit `null` : décrit seulement (VF-10). */
export interface Substitution {
  readonly description: string;
  readonly prix: number | null;
  readonly estAcceptee: boolean;
  readonly produit: ProduitSubstitue | null;
  readonly ecart: EcartSubstitution | null;
}

/** Substitution saisie : article du fournisseur choisi (`null` : produit seulement décrit), description, prix et décision. */
export interface SaisieSubstitution {
  readonly description: string;
  readonly prix: number | null;
  readonly estAcceptee: boolean;
  readonly produit: { readonly denreeId: string; readonly articleId: string } | null;
}

/** Article proposé en substitut : offre en vigueur du fournisseur de la commande au jour de la livraison (VF-91). */
export interface Substitut {
  readonly articleId: string;
  readonly denreeId: string;
  readonly denree: string;
  readonly uniteId: string;
  readonly codeProduit: string;
  readonly format: string;
  readonly facteur: number;
  readonly prix: number;
}

/** Lieu de stockage du site de la commande, où ranger le lot reçu (VF-91). */
export interface LieuStockage {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

/** Photo d'une non-conformité : contenu lu avec le jeton par son identifiant (VF-91). */
export interface PhotoConstat {
  readonly id: string;
  readonly typeMedia: string;
  readonly taille: number;
  readonly deposeeLe: string;
}

/** Dernier constat d'un article, en unités de commande. */
export interface Constat {
  readonly quantiteLivree: number;
  readonly quantiteRetournee: number;
  readonly quantiteAcceptee: number;
  readonly motifRetourId: string | null;
  readonly substitution: Substitution | null;
  readonly peremptionLe: string | null;
  /** Numéro de lot du fournisseur inscrit au constat (VF-55) ; `null` : non inscrit. */
  readonly numeroLot: string | null;
  /** Lieu de stockage choisi au constat (VF-91) ; `null` : non choisi. */
  readonly lieuStockageId: string | null;
  readonly ecart: EcartLivraison;
  readonly saisie: Acte;
}

/**
 * Article attendu : quantité attendue par cette réception (le reliquat pour une réception suivante) et quantité commandée à l'origine,
 * en unités de commande ; prix convenu ; restante (`null` sans constat) ; dernier constat et photos de la non-conformité.
 */
export interface ArticleReception {
  readonly denreeId: string;
  readonly denree: string;
  readonly uniteId: string;
  readonly codeProduit: string;
  readonly format: string;
  readonly facteur: number;
  readonly commandee: number;
  readonly commandeeInitiale: number;
  readonly prix: number;
  readonly restante: number | null;
  readonly constat: Constat | null;
  readonly photos: readonly PhotoConstat[];
}

/** Réception précédente de la même commande (livraison partielle, VF-91). */
export interface LivraisonPrecedente {
  readonly rang: number;
  readonly numeroBonLivraison: string;
  readonly livreeLe: string;
  readonly attestee: Acte | null;
}

/** Solde du reliquat : motif, qui, quand. */
export interface SoldeReliquat {
  readonly motif: string;
  readonly par: string;
  readonly le: string;
}

export interface RetourRembourse {
  readonly denreeId: string;
  readonly denree: string;
  readonly motifRetourId: string;
  readonly quantite: number;
  readonly prix: number;
  readonly montant: number;
}

/** Demande de remboursement figée à l'attestation (EF-40). */
export interface Remboursement {
  readonly numero: string;
  readonly montant: number;
  readonly emiseLe: string;
  readonly retours: readonly RetourRembourse[];
}

/** Constat de l'avis de livraison du fournisseur sur une ligne (EF-41, ADR 0158) ; un type inconnu du client est montré tel quel. */
export const ECARTS_AVIS = ["CONFORME", "QUANTITE", "MANQUANT", "SUBSTITUTION", "NON_COMMANDE"] as const;
export type EcartAvis = (typeof ECARTS_AVIS)[number] | "INCONNU";

/** Ligne commandée sur laquelle porte un constat de l'avis, en unités de commande. */
export interface LigneCommandeeAvis {
  readonly codeProduit: string;
  readonly denree: string;
  readonly quantite: number;
}

/** Ligne que l'avis annonce : article, quantité (unités de commande), lot et péremption annoncés (`null` : non annoncés). */
export interface LigneAnnonceeAvis {
  readonly codeProduit: string;
  readonly quantite: number;
  readonly lot: string | null;
  readonly peremptionLe: string | null;
}

/** Constat expliqué : la ligne commandée et la ligne annoncée qui le fondent (l'une absente selon le type). */
export interface ConstatAvis {
  readonly type: EcartAvis;
  readonly commandee: LigneCommandeeAvis | null;
  readonly annoncee: LigneAnnonceeAvis | null;
}

/** Avis de livraison le plus récent du fournisseur, proposé à la saisie tant que la réception n'est pas attestée (VF-53). */
export interface AvisReception {
  readonly numero: string;
  readonly recuLe: string;
  readonly livraisonPrevue: string | null;
  readonly estConforme: boolean;
  readonly constats: readonly ConstatAvis[];
}

/**
 * Ce que l'avis propose pour un article encore à constater : quantité livrée (zéro pour un article manquant), lot et péremption
 * annoncés, et, pour une substitution, le code de l'article livré à la place. Rien n'est enregistré sans la saisie de la personne.
 */
export interface PropositionAvis {
  readonly numeroAvis: string;
  readonly type: EcartAvis;
  readonly quantiteLivree: number;
  readonly lot: string | null;
  readonly peremptionLe: string | null;
  readonly codeSubstitut: string | null;
}

/**
 * Réception courante d'une commande envoyée ; version 0 et champs du bon vides tant qu'elle n'est pas commencée. Rang : numéro de la
 * livraison (1, puis 2… pour le reliquat), reliquat et livraisons précédentes (VF-91).
 */
export interface Reception {
  readonly commande: CommandeResume;
  readonly etat: EtatReception;
  readonly rang: number;
  readonly reliquat: Reliquat;
  readonly soldeReliquat: SoldeReliquat | null;
  readonly livraisonsPrecedentes: readonly LivraisonPrecedente[];
  readonly version: number;
  readonly numeroBonLivraison: string | null;
  readonly livreeLe: string | null;
  readonly commencee: Acte | null;
  readonly attestee: Acte | null;
  readonly articles: readonly ArticleReception[];
  readonly montantRetours: number;
  readonly remboursement: Remboursement | null;
  /** Avis du fournisseur proposé à la saisie ; `null` sans avis ou une fois la réception attestée. */
  readonly avis: AvisReception | null;
}

/** Bon de livraison saisi ; vide tant que non saisi (le serveur refuse par champ). */
export interface BonLivraison {
  readonly numeroBonLivraison: string;
  readonly livreeLe: string;
}

/** Constat saisi ; quantités `null` si absentes, motif, péremption, lot du fournisseur et lieu vides si non choisis. */
export interface SaisieConstat {
  readonly quantiteLivree: number | null;
  readonly estConforme: boolean;
  readonly motifRetourId: string;
  readonly quantiteRetournee: number | null;
  readonly substitution: SaisieSubstitution | null;
  readonly peremptionLe: string;
  readonly numeroLot: string;
  readonly lieuStockageId: string;
}
