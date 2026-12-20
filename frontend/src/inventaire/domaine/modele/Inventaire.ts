import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Valeur d'un catalogue du tenant (motif d'ajustement, périodicité, unité) : aucune n'est figée (ADR 0005). */
export interface Reference {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly estEnVigueur: boolean;
}

export interface ReferencesInventaire {
  readonly motifs: readonly Reference[];
  readonly periodicites: readonly Reference[];
  readonly unites: readonly Reference[];
}

/**
 * Paramètres du tenant : seuil d'écart (en %) au-delà duquel un compte est à confirmer, comptage à l'aveugle, et délai (en jours)
 * en deçà duquel un lot ou un produit congelé approche de son échéance (VF-12).
 */
export interface ParametresInventaire {
  readonly seuilEcart: number;
  readonly comptageAveugle: boolean;
  /** Absent d'un serveur antérieur à VF-12. */
  readonly delaiEcheanceJours?: number;
  readonly version: number;
}

/** Saisie des paramètres, telle qu'écrite (le serveur valide) ; sans délai d'échéance, le serveur garde celui du tenant. */
export interface SaisieParametres {
  readonly seuilEcart: string;
  readonly comptageAveugle: boolean;
  readonly delaiEcheanceJours?: string;
}

/** Valeur de l'inventaire d'un site de la portée (EF-31). */
export interface ValeurSite {
  readonly siteId: string;
  readonly code: string;
  readonly nom: string;
  readonly valeur: number;
  readonly nombreDenrees: number;
}

export interface DernierePrise {
  readonly id: string;
  readonly periodiciteId: string;
  readonly termineeLe: string;
  readonly ecartValeur: number;
}

export interface PriseEnCours {
  readonly id: string;
  readonly periodiciteId: string;
  readonly commenceeLe: string;
  readonly commenceePar: string | null;
}

/** Synthèse d'un site : valeur, denrées à surveiller, dernière prise terminée et prise en cours. */
export interface SyntheseSite {
  readonly siteId: string;
  readonly valeur: number;
  readonly nombreDenrees: number;
  readonly nombreNegatifs: number;
  readonly nombreHorsSeuil: number;
  readonly seuilEcart: number;
  readonly dernierePrise: DernierePrise | null;
  readonly priseEnCours: PriseEnCours | null;
}

/** Alerte écrite d'une denrée : stock théorique négatif, ou écart de la dernière prise au-delà du seuil. */
export const ALERTES = ["STOCK_NEGATIF", "ECART_HORS_SEUIL"] as const;

export type AlerteDenree = (typeof ALERTES)[number];

/** Écart constaté à la dernière prise terminée : compté − théorique au moment de la terminaison. */
export interface DernierComptage {
  readonly quantite: number;
  readonly le: string;
  readonly ecart: number;
  readonly ecartPourcentage: number | null;
  readonly estHorsSeuil: boolean;
}

/** Inventaire théorique d'une denrée au site (EF-33), dans son unité principale, et sa valeur au coût moyen (EF-31). */
export interface PositionDenree {
  readonly denreeId: string;
  readonly code: string;
  readonly nom: string;
  readonly unitePrincipaleId: string;
  readonly theorique: number;
  readonly valeur: number;
  readonly coutUnitaire: number;
  readonly dernierComptage: DernierComptage | null;
  readonly alerte: AlerteDenree | null;
}

/** Nature d'un mouvement : invariant du domaine (MCD) ; le libellé est traduit. */
export const NATURES = ["ENTREE", "SORTIE_PRODUCTION", "SORTIE_TRAITEUR", "PERTE", "TRANSFERT", "AJUSTEMENT"] as const;

export type NatureMouvement = (typeof NATURES)[number] | "AUTRE";

export interface Origine {
  readonly type: string;
  readonly id: string;
}

/** Mouvement du journal, en ajout seul : jamais modifié ni supprimé. */
export interface Mouvement {
  readonly id: string;
  readonly nature: NatureMouvement;
  readonly denreeId: string;
  readonly nomDenree: string | null;
  readonly quantite: number;
  readonly uniteId: string;
  readonly coutUnitaire: number;
  readonly valeur: number;
  readonly motifId: string | null;
  readonly commentaire: string | null;
  readonly origine: Origine | null;
  readonly auteur: string | null;
  readonly survenuLe: string;
}

/** Période civile (« AAAA-MM-JJ ») ; vide : la période par défaut du serveur. */
export interface Periode {
  readonly du: string;
  readonly au: string;
}

export interface QuantiteValeur {
  readonly quantite: number;
  readonly valeur: number;
}

/** Bilan d'une denrée sur la période (EF-35) : quantités entrées, utilisées et corrigées, avec leur valeur. */
export interface LigneBilan {
  readonly denreeId: string;
  readonly code: string;
  readonly nom: string;
  readonly unitePrincipaleId: string;
  readonly entrees: QuantiteValeur;
  readonly utilisations: QuantiteValeur;
  readonly corrections: QuantiteValeur;
}

export type EtatPrise = "EN_COURS" | "TERMINEE";

/** Prise d'inventaire d'un site (EF-32), telle que listée. */
export interface PriseResume {
  readonly id: string;
  readonly periodiciteId: string;
  readonly etat: EtatPrise;
  readonly commenceeLe: string;
  readonly commenceePar: string | null;
  readonly termineeLe: string | null;
  readonly comptees: number;
  readonly aCompter: number;
}

export interface Prise extends PriseResume {
  readonly siteId: string;
  readonly aConfirmer: number;
  readonly comptageAveugle: boolean;
  readonly seuilEcart: number;
}

/**
 * Article d'une prise. Le théorique n'est connu que si le comptage n'est pas à l'aveugle, si le compte est à confirmer (écart hors
 * seuil, EF-63) ou si la prise est terminée.
 */
export interface LignePrise {
  readonly denreeId: string;
  readonly code: string;
  readonly nom: string;
  readonly unitePrincipaleId: string;
  readonly unites: readonly string[];
  readonly quantite: number | null;
  readonly aConfirmer: boolean;
  readonly theorique: number | null;
  readonly ecart: number | null;
  readonly ecartPourcentage: number | null;
}

/** Ajustement motivé, tel que saisi ; la quantité est signée (le serveur valide). */
export interface SaisieAjustement {
  readonly denreeId: string;
  readonly quantite: string;
  readonly uniteId: string;
  readonly motifId: string;
  readonly commentaire: string;
}

/** Compte d'un article ; `confirme` : le compte est maintenu malgré un écart hors seuil. */
export interface SaisieComptage {
  readonly quantite: string;
  readonly uniteId: string;
  readonly confirme: boolean;
}

export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
}

/** Échéance d'une date limite (péremption, utiliser avant) au regard du délai du tenant : invariant du domaine, libellé traduit. */
export const ECHEANCES = ["DEPASSEE", "PROCHE"] as const;

export type Echeance = (typeof ECHEANCES)[number];

export interface LieuLot {
  readonly id: string;
  readonly nom: string | null;
}

/** Lot d'une denrée au site (VF-12, EF-34) : ce qui en reste, dans l'unité principale ; il ne porte pas de valeur propre. */
export interface Lot {
  readonly id: string;
  readonly denreeId: string;
  readonly code: string;
  readonly nom: string;
  readonly uniteId: string;
  readonly numero: string | null;
  readonly quantiteRestante: number;
  readonly peremption: string | null;
  readonly congeleLe: string | null;
  readonly lieu: LieuLot | null;
  readonly echeance: Echeance | null;
}

/**
 * Filtres des lots d'un site : ceux qui approchent de leur échéance ; ceux dont le numéro de lot du fournisseur contient ce texte
 * (rappel de produits, VF-55 ; vide : tous).
 */
export interface FiltreLots {
  readonly aEcheance: boolean;
  readonly numero: string;
}

/** Inscription en lot d'une partie du stock présent hors lot, telle que saisie (le serveur valide). */
export interface SaisieLot {
  readonly denreeId: string;
  readonly quantite: string;
  readonly uniteId: string;
  readonly peremption: string;
  readonly numero: string;
  readonly lieuId: string;
}

/** Lieu de stockage du site (données du tenant). */
export interface LieuStockage {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

/** Surplus de production encore utilisable, avec les portions qui restent à congeler. */
export interface SurplusCongelable {
  readonly id: string;
  readonly nomMets: string;
  readonly portions: number;
  readonly portionsCongelables: number;
  readonly jour: string;
  readonly utiliserAuPlusTard: string;
}

/** Ce que propose la saisie d'une congélation : lieux du site, durées de conservation du tenant, surplus congelables. */
export interface ReferencesCongelation {
  readonly lieux: readonly LieuStockage[];
  readonly durees: readonly Reference[];
  readonly surplus: readonly SurplusCongelable[];
}

export type TypeProduitCongele = "DENREE" | "SURPLUS";

export interface ProduitCongele {
  readonly type: TypeProduitCongele;
  readonly nom: string;
  readonly denreeId: string | null;
  readonly lotId: string | null;
  readonly numeroLot: string | null;
  readonly surplusId: string | null;
}

/** Inscription au registre de congélation (VF-12, EF-44), en ajout seul ; la date limite est calculée par le serveur. */
export interface Congelation {
  readonly id: string;
  readonly produit: ProduitCongele;
  readonly quantite: number;
  readonly restante: number;
  readonly uniteId: string | null;
  readonly congeleLe: string;
  readonly duree: { readonly id: string; readonly code: string };
  readonly emplacement: { readonly lieuId: string; readonly nomLieu: string; readonly precision: string | null };
  readonly utiliserAuPlusTard: string;
  readonly echeance: Echeance | null;
  readonly auteur: string | null;
  readonly enregistreLe: string;
}

/** Nature de ce qu'on congèle : invariant du domaine, libellé traduit. */
export const PRODUITS_CONGELABLES = ["surplus", "denree"] as const;

export type ProduitCongelable = (typeof PRODUITS_CONGELABLES)[number];

/** Congélation telle que saisie : un surplus (en portions) ou une denrée (d'un lot, ou du stock hors lot). */
export interface SaisieCongelation {
  readonly produit: ProduitCongelable;
  readonly surplusId: string;
  readonly denreeId: string;
  readonly lotId: string;
  readonly quantite: string;
  readonly uniteId: string;
  readonly congeleLe: string;
  readonly dureeId: string;
  readonly lieuId: string;
  readonly precision: string;
}
