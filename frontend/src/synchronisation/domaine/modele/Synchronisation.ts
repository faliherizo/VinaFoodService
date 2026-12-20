/**
 * Tablette hors ligne (VF-15 ; EF-38, EF-58, ENF-15 ; ADR 0102, 0153) : données d'un site téléchargées, saisies locales mises en
 * file, résultats du rejeu idempotent par le serveur.
 */

export type TypeOperation = "CONSTAT_RECEPTION" | "COMPTE_INVENTAIRE" | "PRODUCTION_REPAS" | "SURPLUS_REPAS" | "CONGELATION_SURPLUS"
  | "SORTIE_CONGELATION" | "INSCRIPTION_LOT";

/** En attente d'envoi, puis le résultat rendu par le serveur. */
export type StatutOperation = "EN_ATTENTE" | "APPLIQUEE" | "DOUBLON" | "CONFLIT" | "REFUSEE";

/**
 * Constat d'un article reçu, sur la version lue de la réception (unités de commande) ; date de péremption et numéro de lot du
 * fournisseur inscrits (VF-55), `null` s'ils ne le sont pas — absents des saisies mises en file avant VF-55 et gardées par la tablette.
 */
export interface ConstatHorsLigne {
  readonly commandeId: string;
  readonly denreeId: string;
  readonly versionLue: number;
  readonly quantiteLivree: number;
  readonly estConforme: boolean;
  readonly motifRetourId: string | null;
  readonly quantiteRetournee: number | null;
  readonly peremptionLe?: string | null;
  readonly numeroLot?: string | null;
}

/** Compte d'une denrée à une prise, dans l'unité principale ; `luLe` : instant du téléchargement des données. */
export interface CompteHorsLigne {
  readonly priseId: string;
  readonly denreeId: string;
  readonly quantite: number;
  readonly uniteId: string;
  readonly estConfirme: boolean;
  readonly luLe: string;
}

/** Repas d'un site un jour donné : le registre de production y est tenu par mets (VF-40). */
export interface RepasHorsLigne {
  readonly siteId: string;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly recetteId: string;
}

/** Portions produites et servies d'un mets ; `luLe` : dernière saisie du serveur lue (conflit si une autre personne a saisi depuis). */
export interface ProductionHorsLigne extends RepasHorsLigne {
  readonly planifiee: number;
  readonly produite: number | null;
  readonly servie: number | null;
  readonly motifEcart: string | null;
  readonly luLe: string | null;
}

/** Surplus d'un repas, conservé à un lieu jusqu'à une date limite facultative. */
export interface SurplusHorsLigne extends RepasHorsLigne {
  readonly portions: number;
  readonly lieuId: string | null;
  readonly utiliserAuPlusTard: string | null;
}

/** Mise au congélateur d'un surplus : toutes ses portions si `portions` est absent. */
export interface CongelationHorsLigne {
  readonly siteId: string;
  readonly surplusId: string;
  readonly portions: number | null;
  readonly congeleLe: string | null;
  readonly dureeId: string | null;
  readonly lieuId: string | null;
  readonly precision: string | null;
}

/** Sortie de portions d'un surplus congelé ; `luLe` : instant du téléchargement du registre. */
export interface SortieCongelationHorsLigne {
  readonly congelationId: string;
  readonly portions: number | null;
  readonly luLe: string | null;
}

/** Lot reçu inscrit à l'inventaire du site : quantité, péremption, numéro du fournisseur, lieu. */
export interface LotHorsLigne {
  readonly siteId: string;
  readonly denreeId: string;
  readonly quantite: number;
  readonly uniteId: string;
  readonly peremption: string | null;
  readonly numero: string | null;
  readonly lieuId: string | null;
}

export type ChargeOperation =
  | { readonly type: "CONSTAT_RECEPTION"; readonly constat: ConstatHorsLigne }
  | { readonly type: "COMPTE_INVENTAIRE"; readonly compte: CompteHorsLigne }
  | { readonly type: "PRODUCTION_REPAS"; readonly production: ProductionHorsLigne }
  | { readonly type: "SURPLUS_REPAS"; readonly surplus: SurplusHorsLigne }
  | { readonly type: "CONGELATION_SURPLUS"; readonly congelation: CongelationHorsLigne }
  | { readonly type: "SORTIE_CONGELATION"; readonly sortie: SortieCongelationHorsLigne }
  | { readonly type: "INSCRIPTION_LOT"; readonly lot: LotHorsLigne };

/** Donnée du serveur en conflit : auteur (nom affiché, absent s'il est inconnu) et instant. */
export interface ConflitServeur {
  readonly auteur: string | null;
  readonly modifieLe: string;
}

/** Saisie de la tablette : clé d'idempotence, site, instant, ce qu'elle désigne (pour la personne), contenu et statut. */
export interface OperationLocale {
  readonly id: string;
  readonly siteId: string;
  readonly saisieLe: string;
  readonly designation: string;
  readonly charge: ChargeOperation;
  readonly statut: StatutOperation;
  readonly code: string | null;
  readonly conflit: ConflitServeur | null;
}

export interface ResultatSynchronisation {
  readonly operationId: string;
  readonly statut: Exclude<StatutOperation, "EN_ATTENTE">;
  readonly code: string | null;
  readonly version: number | null;
  readonly conflit: ConflitServeur | null;
}

/**
 * Ce que l'avis de livraison le plus récent du fournisseur annonce pour un article (VF-53, VF-55), proposé à la saisie hors ligne comme
 * en ligne : quantité (zéro pour un article manquant), lot et péremption annoncés, code de l'article livré à la place d'une substitution.
 */
export interface AnnoncePaquet {
  readonly numeroAvis: string;
  readonly type: string;
  readonly quantite: number;
  readonly lot: string | null;
  readonly peremptionLe: string | null;
  readonly codeSubstitut: string | null;
}

export interface ArticlePaquet {
  readonly denreeId: string;
  readonly denreeNom: string;
  readonly format: string;
  readonly commandee: number;
  readonly livree: number | null;
  /** Absente d'un paquet téléchargé avant VF-55 et gardé par la tablette. */
  readonly annonce?: AnnoncePaquet | null;
}

export interface ReceptionPaquet {
  readonly commandeId: string;
  readonly numero: string;
  readonly numeroBonLivraison: string;
  readonly livreeLe: string;
  readonly version: number;
  readonly articles: readonly ArticlePaquet[];
}

export interface MotifRetourPaquet {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}

export interface LignePrisePaquet {
  readonly denreeId: string;
  readonly denreeNom: string;
  readonly uniteId: string;
  readonly quantite: number | null;
  readonly compteeLe: string | null;
}

export interface PrisePaquet {
  readonly id: string;
  readonly commenceeLe: string;
  readonly lignes: readonly LignePrisePaquet[];
}

export interface LieuPaquet {
  readonly id: string;
  readonly nom: string;
}

export interface TypeRepasPaquet {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}

export interface ProductionPaquet {
  readonly typeRepasId: string;
  readonly recetteId: string;
  readonly nomMets: string;
  readonly planifiee: number;
  readonly produite: number | null;
  readonly servie: number | null;
  readonly saisieLe: string;
}

/** Registre de production du jour au site (permission `production.enregistrer`). */
export interface JourneePaquet {
  readonly jour: string;
  readonly typesRepas: readonly TypeRepasPaquet[];
  readonly productions: readonly ProductionPaquet[];
  readonly seuilEcartPourcentage: number;
}

export interface SurplusCongelablePaquet {
  readonly surplusId: string;
  readonly nomMets: string;
  readonly jour: string;
  readonly portions: number;
}

export interface SurplusCongelePaquet {
  readonly congelationId: string;
  readonly nom: string;
  readonly restantes: number;
  readonly utiliserAuPlusTard: string | null;
  readonly nomLieu: string | null;
}

/** Registre de congélation du site (permissions `inventaire.ecrire` et `inventaire.lire`). */
export interface CongelationPaquet {
  readonly durees: readonly { readonly id: string; readonly code: string }[];
  readonly congelables: readonly SurplusCongelablePaquet[];
  readonly auCongelateur: readonly SurplusCongelePaquet[];
}

export interface DenreeLotPaquet {
  readonly denreeId: string;
  readonly nom: string;
  readonly uniteId: string;
}

/**
 * Données d'un site téléchargées sur la tablette, valides jusqu'à l'échéance que fixe le tenant. Les registres de production, de
 * congélation et des lots (VF-40) ne sont joints qu'à qui peut y écrire : absents (`null`) sinon.
 */
export interface PaquetSite {
  readonly site: { readonly id: string; readonly nom: string };
  readonly validite: { readonly telechargeLe: string; readonly valideJusquau: string; readonly dureeHeures: number };
  readonly receptions: readonly ReceptionPaquet[];
  readonly motifsRetour: readonly MotifRetourPaquet[];
  readonly prise: PrisePaquet | null;
  readonly lieux: readonly LieuPaquet[];
  readonly production: JourneePaquet | null;
  readonly congelation: CongelationPaquet | null;
  readonly denreesLot: readonly DenreeLotPaquet[] | null;
}

/** Site que la personne peut synchroniser. */
export interface SiteSynchronisable {
  readonly id: string;
  readonly nom: string;
}

/** Choix de la personne devant un conflit : rejouer sa valeur sur la donnée du serveur, ou garder celle du serveur. */
export type ChoixConflit = "mienne" | "serveur";

/** État partagé du bandeau et de l'écran de synchronisation. */
export interface EtatSynchronisation {
  readonly estEnLigne: boolean;
  readonly estChargee: boolean;
  readonly operations: readonly OperationLocale[];
  readonly paquet: PaquetSite | null;
  readonly progression: { readonly faites: number; readonly total: number } | null;
  readonly derniereSynchronisation: string | null;
  readonly erreur: string | null;
}

export type GenreBandeau = "hors-ligne" | "en-ligne" | "synchronisation" | "conflit" | "expire";

/** Résumé du bandeau : genre, compteurs, et progression de la synchronisation en cours (0 sur 0 sinon). */
export interface Bandeau {
  readonly genre: GenreBandeau;
  readonly enAttente: number;
  readonly conflits: number;
  readonly faites: number;
  readonly total: number;
}
