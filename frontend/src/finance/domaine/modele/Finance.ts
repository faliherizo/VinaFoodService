/** Nature d'un transfert : denrées sorties de l'inventaire, ou mets d'une production centralisée valorisés au coût de revient. */
export type NatureTransfert = "DENREES" | "PRODUCTION_CENTRALISEE";

/** État d'un transfert : l'approbation n'est demandée qu'au-delà du seuil du tenant ; annulé en transit, il est revenu à l'émetteur. */
export type EtatTransfert = "A_APPROUVER" | "EN_TRANSIT" | "RECU" | "REFUSE" | "ANNULE";

/** Onglet de la liste des transferts d'un site. */
export type SensTransferts = "ENVOYES" | "RECUS" | "A_APPROUVER";

export const NATURES: readonly NatureTransfert[] = ["DENREES", "PRODUCTION_CENTRALISEE"];

/** Valeur d'un référentiel du tenant (type de charge interne, unité), libellée par langue. */
export interface ValeurReference {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly enVigueur: boolean;
}

/** Site du tenant : lisible (finance.lire) et émetteur (finance.transferer) selon la portée de l'utilisateur. */
export interface SiteTransfert {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly actif: boolean;
  readonly lisible: boolean;
  readonly emetteur: boolean;
}

export interface ReferencesFinance {
  readonly typesCharge: readonly ValeurReference[];
  readonly unites: readonly ValeurReference[];
  readonly sites: readonly SiteTransfert[];
  /** `null` : aucun seuil, aucun transfert n'attend d'approbation. */
  readonly seuilApprobation: number | null;
  readonly cataloguesManquants: readonly string[];
}

/** Denrée ou mets qu'un transfert peut déplacer ; un mets se compte en portions (aucune unité). */
export interface ObjetTransferable {
  readonly id: string;
  readonly nom: string;
  readonly uniteId: string | null;
}

export interface ContenuTransfert {
  readonly premierObjet: string;
  readonly premiereQuantite: number;
  readonly premiereUniteId: string | null;
  readonly nombreLignes: number;
}

export interface Transfert {
  readonly id: string;
  readonly numero: string;
  readonly nature: NatureTransfert;
  readonly siteEmetteurId: string;
  readonly siteBeneficiaireId: string;
  readonly typeChargeId: string;
  readonly etat: EtatTransfert;
  readonly valeur: number;
  readonly chargeInterne: number | null;
  readonly contenu: ContenuTransfert;
  readonly envoyeLe: string;
}

/** Lot d'une denrée (VF-58) : en stock au site émetteur, ou part d'une ligne de transfert ; `null` quand l'information manque. */
export interface LotTransfert {
  readonly lotId: string;
  readonly numero: string | null;
  readonly peremption: string | null;
  readonly congeleLe: string | null;
  readonly quantite: number;
}

export interface LigneTransfert {
  readonly rang: number;
  readonly objetId: string;
  readonly objetNom: string;
  readonly uniteId: string | null;
  readonly quantite: number;
  readonly quantiteRecue: number | null;
  readonly coutUnitaire: number;
  readonly valeur: number;
  /** Lots désignés à l'envoi, puis ceux réellement sortis à l'expédition. */
  readonly lots: readonly LotTransfert[];
}

export interface ActeTransfert {
  readonly par: string;
  readonly le: string;
}

export interface DetailTransfert {
  readonly transfert: Transfert;
  readonly lignes: readonly LigneTransfert[];
  readonly actes: {
    readonly envoi: ActeTransfert;
    readonly decision: ActeTransfert | null;
    readonly motifRefus: string | null;
    readonly reception: ActeTransfert | null;
    readonly motifEcart: string | null;
    readonly annulation: ActeTransfert | null;
    readonly motifAnnulation: string | null;
  };
  readonly chargeInterne: { readonly id: string; readonly montant: number; readonly typeChargeId: string; readonly inscriteLe: string } | null;
  readonly version: number;
}

export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

/** Lot désigné d'une ligne d'envoi : quantité telle que tapée. */
export interface LotDesigne {
  readonly lotId: string;
  readonly quantite: string;
}

/** Ligne saisie d'un envoi : quantité telle que tapée (le serveur la contrôle) et lots désignés (aucun : premier périmé, premier sorti). */
export interface LigneEnvoi {
  readonly objetId: string;
  readonly quantite: string;
  readonly lots?: readonly LotDesigne[];
}

export interface SaisieTransfert {
  readonly nature: NatureTransfert;
  readonly siteEmetteurId: string;
  readonly siteBeneficiaireId: string;
  readonly typeChargeId: string;
  readonly lignes: readonly LigneEnvoi[];
}

export interface TransfertCree {
  readonly id: string;
  readonly numero: string;
  readonly etat: EtatTransfert;
}

/** Quantités reçues dans l'ordre des lignes ; un écart exige un motif. */
export interface SaisieReception {
  readonly quantitesRecues: readonly string[];
  readonly motif: string;
}

export interface ParametresFinance {
  readonly seuilApprobation: number | null;
  readonly version: number;
}
