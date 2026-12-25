import type { PageListe } from "./Reprise";

/** Échanges assurés par le connecteur financier (VF-27, I7 à I9). */
export type CapaciteComptable = "BUDGETS" | "FACTURES" | "PAIEMENTS" | "ENGAGEMENTS" | "DEMANDES";
export const CAPACITES_COMPTABLES: readonly CapaciteComptable[] = ["BUDGETS", "FACTURES", "PAIEMENTS", "ENGAGEMENTS", "DEMANDES"];

/** Codes du système comptable que le tenant relie à ses objets. */
export type TypeCorrespondance = "CENTRE_COUTS" | "FOURNISSEUR" | "ARTICLE";
export const TYPES_CORRESPONDANCE: readonly TypeCorrespondance[] = ["CENTRE_COUTS", "FOURNISSEUR", "ARTICLE"];

/** Données chargées depuis le système comptable. */
export type TypeChargement = "BUDGETS" | "FACTURES" | "PAIEMENTS";
export const TYPES_CHARGEMENT: readonly TypeChargement[] = ["BUDGETS", "FACTURES", "PAIEMENTS"];

/** Réglage : donnée du tenant ; le secret n'est jamais que son nom au coffre. */
export interface ReglageFinancier {
  readonly protocole: string;
  readonly adresse: string | null;
  readonly jeton: string | null;
  readonly secret: string | null;
  readonly capacites: readonly CapaciteComptable[];
  readonly frequenceBudgetsHeures: number;
  readonly frequenceFacturesHeures: number;
  readonly actif: boolean;
}

export interface SanteFinanciere {
  readonly dernierSucces: string | null;
  readonly dernierEchec: string | null;
  readonly dernierCode: string | null;
  readonly echecsConsecutifs: number;
  readonly ouvertJusqua: string | null;
}

export interface FraicheurComptable {
  readonly dernierChargement: string | null;
  readonly dernierEchec: string | null;
  readonly enRetard: boolean;
}

export interface ConnecteurFinancier {
  readonly reglage: ReglageFinancier;
  readonly sante: SanteFinanciere;
  readonly prochains: { readonly budgets: string | null; readonly factures: string | null; readonly paiements: string | null };
  readonly fraicheur: FraicheurComptable;
  readonly version: number;
}

export interface Correspondance {
  readonly type: TypeCorrespondance;
  readonly code: string;
  readonly interne: string;
}

export interface ObjetInterne {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

export type EtatEnvoiComptable = "EN_ATTENTE" | "ENVOYE" | "ABANDONNE";
export const ETATS_ENVOI_COMPTABLE: readonly EtatEnvoiComptable[] = ["EN_ATTENTE", "ENVOYE", "ABANDONNE"];

export interface EnvoiComptable {
  readonly id: string;
  readonly type: string;
  readonly reference: string;
  readonly etat: EtatEnvoiComptable;
  readonly essais: number;
  readonly prochainEssai: string | null;
  readonly dernierCode: string | null;
  readonly programmeLe: string;
  readonly envoyeLe: string | null;
}

export interface ChargementComptable {
  readonly id: string;
  readonly type: TypeChargement;
  readonly declenchement: string;
  readonly fin: string;
  readonly echec: string | null;
  readonly lues: number;
  readonly importees: number;
  readonly dejaPresentes: number;
  readonly rejetees: number;
}

export interface LigneRejetee {
  readonly rang: number;
  readonly reference: string | null;
  readonly motif: string;
}

export type { PageListe };

/** Stratégie OData dont le profil nomme les collections et les champs (VF-47, ADR 0175). */
export const PROTOCOLE_ODATA = "sap-btp-odata";

/** Collections OData lues ou écrites ; les lignes de facture sont une navigation développée des factures. */
export type CollectionOData = "BUDGETS" | "FACTURES" | "LIGNES_FACTURE" | "PAIEMENTS" | "ENGAGEMENTS" | "DEMANDES";
export const COLLECTIONS_ODATA: readonly CollectionOData[] = ["BUDGETS", "FACTURES", "LIGNES_FACTURE", "PAIEMENTS", "ENGAGEMENTS", "DEMANDES"];

/** Champs logiques lus ou écrits par le connecteur, dont le tenant nomme l'équivalent distant. */
export type ChampOData = "DOCUMENT" | "CENTRE_COUTS" | "EXERCICE" | "MONTANTS_MENSUELS" | "DEVISE" | "FOURNISSEUR" | "NUMERO_FACTURE"
  | "DATE_FACTURE" | "COMMANDE" | "ARTICLE" | "QUANTITE" | "PRIX_NET" | "DATE_PAIEMENT" | "MONTANT" | "REFERENCE" | "NATURE"
  | "DATE_IMPUTATION";
export const CHAMPS_ODATA: readonly ChampOData[] = ["DOCUMENT", "CENTRE_COUTS", "EXERCICE", "MONTANTS_MENSUELS", "DEVISE", "FOURNISSEUR",
  "NUMERO_FACTURE", "DATE_FACTURE", "COMMANDE", "ARTICLE", "QUANTITE", "PRIX_NET", "DATE_PAIEMENT", "MONTANT", "REFERENCE", "NATURE",
  "DATE_IMPUTATION"];

/** Envoi des identifiants du client au point de jeton : en-tête Basic, ou corps du formulaire. */
export type EnvoiSecret = "BASIC" | "CORPS";
export const ENVOIS_SECRET: readonly EnvoiSecret[] = ["BASIC", "CORPS"];

/** Profil OData du connecteur : version 0 tant que le profil par défaut s'applique. */
export interface ProfilOData {
  readonly collections: Readonly<Record<CollectionOData, string>>;
  readonly champs: Readonly<Record<ChampOData, string>>;
  readonly filtreIncremental: string;
  readonly envoiSecret: EnvoiSecret;
  readonly version: number;
}
