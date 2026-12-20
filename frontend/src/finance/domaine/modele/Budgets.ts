/**
 * Budgets par site et prestataire, engagements, comptes à payer, débours et prévisionnel hebdomadaire (VF-22, EF-51 à EF-53).
 * Montants dans la devise du tenant ; jours civils ISO (`AAAA-MM-JJ`) ; semaines ISO (`AAAA-Www`).
 */
export const FREQUENCES = ["HEBDOMADAIRE", "BIMENSUELLE", "MENSUELLE", "TRIMESTRIELLE", "ANNUELLE"] as const;
export type Frequence = (typeof FREQUENCES)[number];

export const STATUTS_BUDGET = ["CONFORME", "AVERTISSEMENT", "CRITIQUE", "SANS_BUDGET"] as const;
export type StatutBudget = (typeof STATUTS_BUDGET)[number];

export const ETATS_BUDGET = ["BROUILLON", "APPROUVE"] as const;
export type EtatBudget = (typeof ETATS_BUDGET)[number];

export const NATURES_ECRITURE = ["ENGAGEMENT", "COMPTE_A_PAYER", "DEBOURS", "CHARGE_INTERNE", "AJUSTEMENT"] as const;
export type NatureEcriture = (typeof NATURES_ECRITURE)[number];

/** Nombre de montants d'un budget : un par mois de l'exercice. */
export const MOIS_EXERCICE = 12;

export interface SiteBudget {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly prestataireId: string | null;
  readonly prestataireNom: string | null;
}

export interface ParametresBudget {
  readonly seuilAvertissement: number;
  readonly seuilCritique: number;
  readonly version: number;
}

export interface ReferencesBudgets {
  readonly exerciceCourant: number;
  readonly aujourdhui: string;
  readonly semaineCourante: string;
  /** Portée limitée à ses sites (prestataire, chef) : le filtre « Prestataire » disparaît. */
  readonly porteeLimitee: boolean;
  readonly sites: readonly SiteBudget[];
  readonly prestataires: readonly { readonly id: string; readonly nom: string }[];
  readonly frequences: readonly Frequence[];
  readonly parametres: ParametresBudget;
  /** Jour de la dernière écriture comptable reçue ; `null` : aucune. */
  readonly derniereEcriture: string | null;
  /** Fraîcheur des données reçues du connecteur financier (VF-27). */
  readonly donneesComptables: DonneesComptables;
}

/** Fraîcheur des données comptables : dernier chargement réussi, dernier échoué ; en retard quand l'échec est le plus récent. */
export interface DonneesComptables {
  readonly connecteurActif: boolean;
  readonly dernierChargement: string | null;
  readonly dernierEchec: string | null;
  readonly enRetard: boolean;
}

export interface FiltresBudgets {
  readonly exercice: number;
  /** Vide : tous les sites de la portée. */
  readonly siteId: string;
  /** Vide : tous les prestataires. */
  readonly prestataireId: string;
  readonly frequence: Frequence;
}

export interface MontantsConsommation {
  readonly budgetAnnuel: number;
  readonly budgetAuJour: number;
  readonly realise: number;
  readonly engage: number;
  readonly aPayer: number;
  readonly debours: number;
  readonly disponible: number;
  readonly ecartPourcentage: number | null;
  readonly statut: StatutBudget;
}

/** Part d'un prestataire dans la consommation d'un site : son budget sur sa période de service (ADR 0173). */
export interface PartPrestataire {
  readonly budgetId: string;
  readonly prestataireId: string;
  readonly prestataireNom: string;
  readonly du: string;
  readonly au: string;
  readonly etatBudget: EtatBudget;
  readonly budgetAnnuel: number;
  readonly budgetAuJour: number;
  readonly realise: number;
  readonly engage: number;
  readonly disponible: number;
  readonly ecartPourcentage: number | null;
  readonly statut: StatutBudget;
}

export interface ConsommationSite extends MontantsConsommation {
  readonly siteId: string;
  readonly siteCode: string;
  readonly siteNom: string;
  readonly prestataireId: string | null;
  readonly prestataireNom: string | null;
  readonly budgetId: string | null;
  readonly etatBudget: EtatBudget | null;
  /** Un budget par prestataire ayant desservi le site pendant l'exercice. */
  readonly parts: readonly PartPrestataire[];
  /** Écritures qu'aucune période de service ne couvre. */
  readonly nonAttribue: { readonly realise: number; readonly engage: number };
}

export interface PeriodeConsommation {
  readonly code: string;
  readonly du: string;
  readonly au: string;
  readonly budget: number;
  readonly realise: number;
  readonly engage: number;
}

export interface Consommation {
  readonly exercice: number;
  readonly du: string;
  readonly au: string;
  readonly aujourdhui: string;
  /** Part de l'exercice écoulée, en pourcentage. */
  readonly partEcoulee: number;
  readonly devise: string;
  readonly frequence: Frequence;
  readonly seuils: { readonly avertissement: number; readonly critique: number };
  readonly indicateurs: MontantsConsommation;
  readonly sites: readonly ConsommationSite[];
  readonly periodes: readonly PeriodeConsommation[];
}

export interface FacteursPrevisionnel {
  readonly presences: number;
  readonly repasSansMenu: number;
  readonly repasSansPrevision: number;
  readonly recettesNonChiffrees: number;
  readonly coutsPartiels: number;
}

export interface SemainePrevisionnel {
  readonly semaine: string;
  readonly du: string;
  readonly au: string;
  readonly previsionnel: number;
  readonly calcule: number;
  readonly saisi: number | null;
  readonly source: "CALCULE" | "SAISI";
  readonly realise: number;
  readonly facteurs: FacteursPrevisionnel;
}

export interface Previsionnel {
  readonly du: string;
  readonly au: string;
  readonly siteId: string | null;
  /** Un seul site, et la personne peut saisir son prévisionnel. */
  readonly estModifiable: boolean;
  readonly semaines: readonly SemainePrevisionnel[];
}

export interface Budget {
  readonly id: string;
  readonly siteId: string;
  readonly siteNom: string;
  readonly prestataireId: string;
  readonly prestataireNom: string;
  readonly exercice: number;
  /** Période de service du prestataire, dans l'exercice. */
  readonly periodeDu: string;
  readonly periodeAu: string;
  readonly etat: EtatBudget;
  readonly revision: number;
  readonly revisionApprouvee: number | null;
  readonly montantAnnuel: number;
  readonly devise: string;
  readonly version: number;
}

export interface RevisionBudget {
  readonly numero: number;
  readonly montantAnnuel: number;
  readonly saisiePar: string;
  readonly saisieLe: string;
  readonly approuveePar: string | null;
  readonly approuveeLe: string | null;
}

export interface DetailBudget {
  readonly budget: Budget;
  readonly montants: readonly number[];
  readonly montantsApprouves: readonly number[] | null;
  /** La plus récente d'abord. */
  readonly revisions: readonly RevisionBudget[];
}

/** Montant d'origine d'une pièce en devise étrangère et taux qui l'a convertie en devise de tenue (VF-44, ADR 0172). */
export interface Conversion {
  readonly devise: string;
  readonly montant: number;
  readonly taux: number;
  readonly dateEffet: string;
}

export interface Ecriture {
  readonly id: string;
  readonly siteId: string;
  readonly siteNom: string;
  readonly date: string;
  readonly nature: NatureEcriture;
  readonly montant: number;
  readonly devise: string;
  readonly source: string;
  readonly reference: string;
  readonly inscriteLe: string;
  /** Absente pour une pièce tenue dans la devise de tenue. */
  readonly conversion: Conversion | null;
}

export interface CompteAPayer {
  readonly factureId: string;
  readonly numero: string;
  readonly date: string;
  readonly fournisseurNom: string;
  readonly siteId: string;
  readonly siteNom: string;
  readonly montant: number;
  readonly debourse: number;
  readonly solde: number;
  readonly devise: string;
  /** Absente pour une facture dans la devise de tenue. */
  readonly conversion: Conversion | null;
}

export interface PageBudgets<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export interface FiltreListeBudgets {
  readonly exercice: number;
  readonly siteId: string;
  readonly etat: EtatBudget | "";
}

export interface FiltreEcritures {
  readonly exercice: number;
  readonly siteId: string;
  readonly nature: NatureEcriture | "";
}

/** Montants saisis tels qu'écrits : le serveur les contrôle et nomme chaque champ refusé. */
export interface SaisieBudget {
  readonly siteId: string;
  readonly prestataireId: string;
  readonly exercice: string;
  readonly montants: readonly string[];
  /** Vides : la période d'affectation du prestataire dans l'exercice. */
  readonly du: string;
  readonly au: string;
}

export interface SaisieDebours {
  readonly date: string;
  readonly montant: string;
  readonly reference: string;
}

export interface SaisieParametresBudget {
  readonly seuilAvertissement: string;
  readonly seuilCritique: string;
}

/** États de la file de reprise des imputations budgétaires (VF-41). */
export const ETATS_IMPUTATION = ["EN_ATTENTE", "REPRISE", "ABANDONNEE"] as const;
export type EtatImputation = (typeof ETATS_IMPUTATION)[number];

/**
 * Imputation d'un achat ou d'écritures qui a échoué (VF-41, EF-51) : reprise d'office à intervalles croissants, abandonnée après six
 * échecs ; une imputation abandonnée se relance à la main. `reference` : absente pour une commande ou une réception.
 */
export interface ImputationEnReprise {
  readonly id: string;
  readonly genre: "ACHAT" | "ECRITURES";
  readonly source: string;
  readonly faitId: string;
  readonly reference: string | null;
  readonly etat: EtatImputation;
  readonly essais: number;
  readonly prochainEssai: string | null;
  readonly dernierCode: string;
  readonly consigneeLe: string;
  readonly repriseLe: string | null;
}

/** Devise de tenue des livres du tenant, figée dès le premier budget ou la première écriture (VF-44, ADR 0172). */
export interface ParametresDevise {
  readonly deviseTenue: string;
  /** Seuil d'approbation des transferts, renvoyé tel quel : les deux réglages partagent une version. */
  readonly seuilApprobation: number | null;
  readonly version: number;
}

export type SourceTaux = "SAISIE" | "COMPTABLE";

/** Taux daté d'une devise vers la devise de tenue ; en ajout seul, le dernier ajouté fait foi à date égale. */
export interface TauxChange {
  readonly id: string;
  readonly devise: string;
  readonly dateEffet: string;
  readonly taux: number;
  readonly source: SourceTaux;
  readonly ajoutePar: string;
  readonly ajouteLe: string;
}

export interface SaisieTauxChange {
  readonly devise: string;
  readonly dateEffet: string;
  readonly taux: string;
}
