/**
 * Tablette hors ligne (VF-15 ; EF-38, EF-58, ENF-15 ; ADR 0102, 0153) : données d'un site téléchargées, saisies locales mises en
 * file, résultats du rejeu idempotent par le serveur.
 */

export type TypeOperation = "CONSTAT_RECEPTION" | "COMPTE_INVENTAIRE";

/** En attente d'envoi, puis le résultat rendu par le serveur. */
export type StatutOperation = "EN_ATTENTE" | "APPLIQUEE" | "DOUBLON" | "CONFLIT" | "REFUSEE";

/** Constat d'un article reçu, sur la version lue de la réception (unités de commande). */
export interface ConstatHorsLigne {
  readonly commandeId: string;
  readonly denreeId: string;
  readonly versionLue: number;
  readonly quantiteLivree: number;
  readonly estConforme: boolean;
  readonly motifRetourId: string | null;
  readonly quantiteRetournee: number | null;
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

export type ChargeOperation =
  | { readonly type: "CONSTAT_RECEPTION"; readonly constat: ConstatHorsLigne }
  | { readonly type: "COMPTE_INVENTAIRE"; readonly compte: CompteHorsLigne };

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

export interface ArticlePaquet {
  readonly denreeId: string;
  readonly denreeNom: string;
  readonly format: string;
  readonly commandee: number;
  readonly livree: number | null;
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

/** Données d'un site téléchargées sur la tablette, valides jusqu'à l'échéance que fixe le tenant. */
export interface PaquetSite {
  readonly site: { readonly id: string; readonly nom: string };
  readonly validite: { readonly telechargeLe: string; readonly valideJusquau: string; readonly dureeHeures: number };
  readonly receptions: readonly ReceptionPaquet[];
  readonly motifsRetour: readonly MotifRetourPaquet[];
  readonly prise: PrisePaquet | null;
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
