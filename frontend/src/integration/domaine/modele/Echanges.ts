import type { PageListe } from "./Reprise";

export type { PageListe };

/** Échanges assurés par un connecteur fournisseur (VF-28) : prix tirés, bons envoyés, avis de livraison reçus. */
export type Capacite = "PRIX" | "BONS" | "AVIS";
export const CAPACITES: readonly Capacite[] = ["PRIX", "BONS", "AVIS"];

/** Réglage d'un connecteur : donnée du tenant ; le secret n'est jamais que son nom au coffre. */
export interface ReglageConnecteur {
  readonly protocole: string;
  readonly adresse: string | null;
  readonly secret: string | null;
  readonly capacites: readonly Capacite[];
  /** 0 : à la demande seulement. */
  readonly frequenceHeures: number;
  readonly actif: boolean;
}

export interface SanteConnecteur {
  readonly dernierSucces: string | null;
  readonly dernierEchec: string | null;
  readonly dernierCode: string | null;
  readonly echecsConsecutifs: number;
  /** Disjoncteur ouvert jusqu'à cet instant. */
  readonly ouvertJusqua: string | null;
  readonly prochainTirage: string | null;
  readonly quarantaine: number;
}

export interface ConnecteurFournisseur {
  readonly fournisseur: string;
  readonly fournisseurCode: string;
  readonly fournisseurNom: string;
  readonly reglage: ReglageConnecteur;
  readonly sante: SanteConnecteur;
  readonly version: number;
}

export interface FournisseurConnectable {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

export interface HotesAutorises {
  readonly hotes: readonly string[];
  readonly version: number;
}

export type TypeEchange = "PRIX" | "BON" | "AVIS" | "TEST";
export type ResultatEchange = "SUCCES" | "ECHEC" | "REFUSE";

/** Échange résumé : jamais de contenu, de secret ni de donnée personnelle. */
export interface Echange {
  readonly id: string;
  readonly fournisseur: string;
  readonly type: TypeEchange;
  readonly resultat: ResultatEchange;
  readonly le: string;
  readonly dureeMillisecondes: number;
  readonly volume: number;
  readonly quarantaine: number;
  readonly code: string | null;
  readonly reference: string | null;
}

/** État d'un envoi de bon ; « retiré » : bon remplacé par un avenant ou commande annulée avant l'accusé (VF-92). */
export type EtatEnvoi = "EN_ATTENTE" | "ENVOYE" | "ABANDONNE" | "RETIRE";
export const ETATS_ENVOI: readonly EtatEnvoi[] = ["EN_ATTENTE", "ENVOYE", "ABANDONNE", "RETIRE"];

export interface EnvoiBon {
  readonly id: string;
  readonly fournisseur: string;
  readonly numeroCommande: string;
  readonly etat: EtatEnvoi;
  readonly essais: number;
  readonly prochainEssai: string | null;
  readonly dernierCode: string | null;
  readonly envoyeLe: string | null;
}

export interface AvisLivraison {
  readonly id: string;
  readonly numero: string;
  readonly fournisseur: string;
  readonly numeroCommande: string;
  readonly recuLe: string;
  readonly lignes: number;
}

export type TypeEcart = "CONFORME" | "QUANTITE" | "MANQUANT" | "SUBSTITUTION" | "NON_COMMANDE";

/** Ligne de la commande sur laquelle porte un écart. */
export interface LigneCommandeeAvis {
  readonly code: string;
  readonly denree: string;
  readonly quantite: number;
}

/** Ligne annoncée par l'avis sur laquelle porte un écart. */
export interface LigneAnnonceeAvis {
  readonly code: string;
  readonly quantite: number;
}

/** Constat expliqué : la ligne commandée et la ligne annoncée qui le fondent (l'une absente selon le type). */
export interface EcartAvis {
  readonly type: TypeEcart;
  readonly commandee: LigneCommandeeAvis | null;
  readonly annoncee: LigneAnnonceeAvis | null;
  readonly difference: number | null;
}

export interface AvisDetail {
  readonly avis: AvisLivraison;
  readonly livraisonPrevue: string | null;
  readonly conforme: boolean;
  readonly ecarts: readonly EcartAvis[];
}

/** Résultat d'un tirage ou d'un essai de connexion ; `code` : erreur stable d'un échec. */
export interface ResultatTirage {
  readonly type: TypeEchange;
  readonly resultat: ResultatEchange;
  readonly code: string | null;
  readonly lignes: number | null;
  readonly enQuarantaine: number | null;
  /** Essai du connecteur comptable : collections du profil OData absentes des métadonnées (VF-47). */
  readonly absentes?: readonly string[];
}
