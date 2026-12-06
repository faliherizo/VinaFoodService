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
