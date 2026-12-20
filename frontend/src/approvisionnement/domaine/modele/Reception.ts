import type { Acte, CommandeResume } from "./Commande";

/** États d'une réception (VF-10, ADR 0130) ; un état inconnu du client est montré tel quel, jamais modifiable. */
export const ETATS_RECEPTION = ["A_RECEVOIR", "EN_COURS", "ATTESTEE"] as const;
export type EtatReception = (typeof ETATS_RECEPTION)[number] | "INCONNU";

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

/** Produit livré à la place de l'article ; prix `null` : prix convenu. */
export interface Substitution {
  readonly description: string;
  readonly prix: number | null;
  readonly estAcceptee: boolean;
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
  readonly ecart: EcartLivraison;
  readonly saisie: Acte;
}

/** Article attendu : quantité commandée en unités de commande, prix convenu, dernier constat s'il y en a un. */
export interface ArticleReception {
  readonly denreeId: string;
  readonly denree: string;
  readonly uniteId: string;
  readonly codeProduit: string;
  readonly format: string;
  readonly facteur: number;
  readonly commandee: number;
  readonly prix: number;
  readonly constat: Constat | null;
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

/** Réception d'une commande envoyée ; version 0 et champs du bon vides tant qu'elle n'est pas commencée. */
export interface Reception {
  readonly commande: CommandeResume;
  readonly etat: EtatReception;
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

/** Constat saisi ; quantités `null` si absentes, motif, péremption et lot du fournisseur vides si non choisis. */
export interface SaisieConstat {
  readonly quantiteLivree: number | null;
  readonly estConforme: boolean;
  readonly motifRetourId: string;
  readonly quantiteRetournee: number | null;
  readonly substitution: Substitution | null;
  readonly peremptionLe: string;
  readonly numeroLot: string;
}
