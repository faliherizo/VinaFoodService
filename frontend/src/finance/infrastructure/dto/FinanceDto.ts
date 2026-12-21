/** Contrats JSON de l'API finance (docs/api/openapi.json), tels que reçus ou envoyés. */
export interface ValeurFinanceDto {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly enVigueur: boolean;
}

export interface SiteTransfertDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly actif: boolean;
  readonly lisible: boolean;
  readonly emetteur: boolean;
}

export interface ReferencesFinanceDto {
  readonly typesCharge: readonly ValeurFinanceDto[];
  readonly unites: readonly ValeurFinanceDto[];
  readonly sites: readonly SiteTransfertDto[];
  readonly seuilApprobation: number | null;
  readonly cataloguesManquants: readonly string[];
}

export interface ObjetFinanceDto {
  readonly id: string;
  readonly nom: string;
  readonly uniteId: string | null;
}

export interface TransfertDto {
  readonly id: string;
  readonly numero: string;
  readonly nature: string;
  readonly siteEmetteurId: string;
  readonly siteBeneficiaireId: string;
  readonly typeChargeId: string;
  readonly etat: string;
  readonly valeur: number;
  readonly chargeInterne: number | null;
  readonly contenu: { readonly premierObjet: string; readonly premiereQuantite: number; readonly premiereUniteId: string | null;
    readonly nombreLignes: number };
  readonly envoyeLe: string;
}

export interface ActeTransfertDto {
  readonly par: string;
  readonly le: string;
}

export interface LotTransfertDto {
  readonly lotId: string;
  readonly numero: string | null;
  readonly peremption: string | null;
  readonly congeleLe: string | null;
  readonly quantite: number;
}

export interface TransfertDetailDto {
  readonly transfert: TransfertDto;
  readonly lignes: readonly { readonly rang: number; readonly objetId: string; readonly objetNom: string; readonly uniteId: string | null;
    readonly quantite: number; readonly quantiteRecue: number | null; readonly coutUnitaire: number; readonly valeur: number;
    readonly lots?: readonly LotTransfertDto[] | null }[];
  readonly actes: { readonly envoi: ActeTransfertDto; readonly decision: ActeTransfertDto | null; readonly motifRefus: string | null;
    readonly reception: ActeTransfertDto | null; readonly motifEcart: string | null; readonly annulation?: ActeTransfertDto | null;
    readonly motifAnnulation?: string | null };
  readonly chargeInterne: { readonly id: string; readonly montant: number; readonly typeChargeId: string; readonly inscriteLe: string } | null;
  readonly version: number;
}

export interface PageDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export interface TransfertCreeDto {
  readonly id: string;
  readonly numero: string;
  readonly etat: string;
}

export interface ParametresFinanceDto {
  readonly seuilApprobation: number | null;
  readonly version: number;
}
