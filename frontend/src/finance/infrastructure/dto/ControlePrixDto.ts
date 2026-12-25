import type { ConversionDto } from "./BudgetsDto";

/** Contrats JSON de l'API du contrôle des prix facturés (docs/api/openapi.json), tels que reçus ou envoyés. */
export interface TolerancesControleDto {
  readonly tolerancePourcentage: number;
  readonly toleranceMontant: number;
  readonly seuilDoubleControle: number | null;
  readonly version: number;
}

export interface ParametresControleDto extends TolerancesControleDto {
  readonly reponseDemandes: string;
}

export interface ReferencesControleDto {
  readonly perimetre: string;
  readonly fournisseurs: readonly { readonly id: string; readonly nom: string }[];
  readonly sites: readonly { readonly id: string; readonly code: string; readonly nom: string }[];
  readonly semaineCourante: string;
  readonly parametres: TolerancesControleDto & { readonly devise: string };
}

export interface LigneControleeDto {
  readonly factureId: string;
  readonly factureNumero: string;
  readonly fournisseurId: string;
  readonly fournisseurNom: string;
  readonly siteId: string;
  readonly siteNom: string;
  readonly dateFacture: string;
  readonly commandeNumero: string;
  readonly devise: string;
  readonly receptionAttestee: boolean;
  readonly livreeLe: string | null;
  readonly denreeId: string;
  readonly designation: string;
  readonly quantiteFacturee: number;
  readonly prixFacture: number;
  readonly quantiteRecue: number | null;
  readonly prixConvenu: number | null;
  readonly sourcePrix: string | null;
  readonly tolerancePourcentage: number;
  readonly toleranceMontant: number;
  readonly ecartPrix: number;
  readonly ecartQuantite: number;
  readonly ecart: number;
  readonly statut: string;
  readonly suite: string | null;
  readonly demande: { readonly id: string; readonly numero: string; readonly nature: string; readonly etat: string } | null;
  readonly conversion: ConversionDto | null;
  readonly prixOrigine: number | null;
}

export interface PageControleDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export interface ControleHebdomadaireDto {
  readonly semaine: string;
  readonly du: string;
  readonly au: string;
  readonly indicateurs: { readonly facturesControlees: number; readonly lignesEnEcart: number; readonly montantEnEcart: number };
  readonly lignes: PageControleDto<LigneControleeDto>;
}

export interface CommandeAFacturerDto {
  readonly commandeId: string;
  readonly numero: string;
  readonly fournisseurId: string;
  readonly fournisseurNom: string;
  readonly siteId: string;
  readonly siteNom: string;
  readonly receptionAttestee: boolean;
  readonly livreeLe: string | null;
  readonly articles: readonly { readonly denreeId: string; readonly designation: string; readonly codeProduit: string; readonly format: string;
    readonly quantiteCommandee: number; readonly quantiteRecue: number | null; readonly prixCommande: number }[];
}

export interface ActeDto {
  readonly par: string;
  readonly le: string;
}

export interface DemandeDto {
  readonly id: string;
  readonly numero: string;
  readonly nature: string;
  readonly etat: string;
  readonly fournisseurId: string;
  readonly fournisseurNom: string;
  readonly siteId: string;
  readonly factureId: string;
  readonly factureNumero: string;
  readonly montant: number;
  readonly devise: string;
  readonly preparee: ActeDto;
  readonly version: number;
}

export interface DetailDemandeDto {
  readonly demande: DemandeDto;
  readonly motif: string;
  readonly lignes: readonly { readonly denreeId: string; readonly designation: string; readonly montant: number;
    readonly facteurs: { readonly prixConvenu: number | null; readonly prixFacture: number; readonly quantiteFacturee: number;
      readonly quantiteRecue: number | null; readonly sourcePrix: string | null; readonly ecartPrix: number; readonly ecartQuantite: number } }[];
  readonly actes: { readonly preparation: ActeDto; readonly emission: ActeDto | null;
    readonly reponse: (ActeDto & { readonly acceptee: boolean; readonly motifRefus: string | null; readonly canal: string;
      readonly montantAccepte: number | null }) | null;
    readonly reglement: ActeDto | null };
}

export interface DemandeCreeeDto {
  readonly id: string;
  readonly numero: string;
  readonly nature: string;
  readonly montant: number;
}
