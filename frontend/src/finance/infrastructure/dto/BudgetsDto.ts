/** Contrats JSON de l'API des budgets (docs/api/openapi.json), tels que reçus ou envoyés. */
export interface ReferencesBudgetsDto {
  readonly exerciceCourant: number;
  readonly aujourdhui: string;
  readonly semaineCourante: string;
  readonly porteeLimitee: boolean;
  readonly sites: readonly { readonly id: string; readonly code: string; readonly nom: string; readonly prestataireId: string | null;
    readonly prestataireNom: string | null }[];
  readonly prestataires: readonly { readonly id: string; readonly nom: string }[];
  readonly frequences: readonly string[];
  readonly parametres: { readonly seuilAvertissement: number; readonly seuilCritique: number; readonly version: number };
  readonly derniereEcriture: string | null;
  readonly donneesComptables: { readonly connecteurActif: boolean; readonly dernierChargement?: string | null;
    readonly dernierEchec?: string | null; readonly enRetard: boolean };
}

export interface MontantsConsommationDto {
  readonly budgetAnnuel: number;
  readonly budgetAuJour: number;
  readonly realise: number;
  readonly engage: number;
  readonly aPayer: number;
  readonly debours: number;
  readonly disponible: number;
  readonly ecartPourcentage: number | null;
  readonly statut: string;
}

export interface ConsommationSiteDto extends MontantsConsommationDto {
  readonly siteId: string;
  readonly siteCode: string;
  readonly siteNom: string;
  readonly prestataireId: string | null;
  readonly prestataireNom: string | null;
  readonly budgetId: string | null;
  readonly etatBudget: string | null;
  readonly parts: readonly PartPrestataireDto[];
  readonly nonAttribueRealise: number;
  readonly nonAttribueEngage: number;
}

export interface PartPrestataireDto {
  readonly budgetId: string;
  readonly prestataireId: string;
  readonly prestataireNom: string;
  readonly du: string;
  readonly au: string;
  readonly etatBudget: string;
  readonly budgetAnnuel: number;
  readonly budgetAuJour: number;
  readonly realise: number;
  readonly engage: number;
  readonly disponible: number;
  readonly ecartPourcentage: number | null;
  readonly statut: string;
}

export interface ConsommationDto {
  readonly exercice: number;
  readonly du: string;
  readonly au: string;
  readonly aujourdhui: string;
  readonly partEcoulee: number;
  readonly devise: string;
  readonly frequence: string;
  readonly seuils: { readonly avertissement: number; readonly critique: number };
  readonly indicateurs: MontantsConsommationDto;
  readonly sites: readonly ConsommationSiteDto[];
  readonly periodes: readonly { readonly code: string; readonly du: string; readonly au: string; readonly budget: number; readonly realise: number;
    readonly engage: number }[];
}

export interface SemainePrevisionnelDto {
  readonly semaine: string;
  readonly du: string;
  readonly au: string;
  readonly previsionnel: number;
  readonly calcule: number;
  readonly saisi: number | null;
  readonly source: string;
  readonly realise: number;
  readonly facteurs: { readonly presences: number; readonly repasSansMenu: number; readonly repasSansPrevision: number;
    readonly recettesNonChiffrees: number; readonly coutsPartiels: number };
}

export interface PrevisionnelDto {
  readonly du: string;
  readonly au: string;
  readonly siteId: string | null;
  readonly estModifiable: boolean;
  readonly semaines: readonly SemainePrevisionnelDto[];
}

export interface BudgetDto {
  readonly id: string;
  readonly siteId: string;
  readonly siteNom: string;
  readonly prestataireId: string;
  readonly prestataireNom: string;
  readonly exercice: number;
  readonly periodeDu: string;
  readonly periodeAu: string;
  readonly etat: string;
  readonly revision: number;
  readonly revisionApprouvee: number | null;
  readonly montantAnnuel: number;
  readonly devise: string;
  readonly version: number;
}

export interface DetailBudgetDto {
  readonly budget: BudgetDto;
  readonly montants: readonly number[];
  readonly montantsApprouves: readonly number[] | null;
  readonly revisions: readonly { readonly numero: number; readonly montantAnnuel: number; readonly saisiePar: string; readonly saisieLe: string;
    readonly approuveePar: string | null; readonly approuveeLe: string | null }[];
}

export interface EcritureDto {
  readonly id: string;
  readonly siteId: string;
  readonly siteNom: string;
  readonly date: string;
  readonly nature: string;
  readonly montant: number;
  readonly devise: string;
  readonly source: string;
  readonly reference: string;
  readonly inscriteLe: string;
  readonly conversion: ConversionDto | null;
}

export interface CompteAPayerDto {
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
  readonly conversion: ConversionDto | null;
}

export interface PageBudgetsDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}

export interface ImputationEnRepriseDto {
  readonly id: string;
  readonly genre: "ACHAT" | "ECRITURES";
  readonly source: string;
  readonly faitId: string;
  readonly reference: string | null;
  readonly etat: "EN_ATTENTE" | "REPRISE" | "ABANDONNEE";
  readonly essais: number;
  readonly prochainEssai: string | null;
  readonly dernierCode: string;
  readonly consigneeLe: string;
  readonly repriseLe: string | null;
}

export interface ConversionDto {
  readonly devise: string;
  readonly montant: number;
  readonly taux: number;
  readonly dateEffet: string;
}

export interface ParametresDeviseDto {
  readonly seuilApprobation: number | null;
  readonly deviseTenue: string;
  readonly version: number;
}

export interface TauxChangeDto {
  readonly id: string;
  readonly devise: string;
  readonly dateEffet: string;
  readonly taux: number;
  readonly source: string;
  readonly ajoutePar: string;
  readonly ajouteLe: string;
}
