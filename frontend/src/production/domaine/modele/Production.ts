import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Site du tenant (le serveur ne rend que ceux de la portée de l'utilisateur). */
export interface Site {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly estActif: boolean;
}

/** Valeur d'un catalogue désigné par le tenant (ADR 0005) ; une valeur retirée reste lisible, jamais proposée à la saisie. */
export interface Reference {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly estEnVigueur: boolean;
}

/** Lieu de stockage d'un site ; son type (sec, réfrigéré, congélateur…) dit la conservation. */
export interface Lieu {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly typeId: string | null;
}

/** Référentiels du tenant utiles à la production d'un site, et les rôles de catalogue que le tenant n'a pas désignés. */
export interface ReferencesProduction {
  readonly typesRepas: readonly Reference[];
  readonly categoriesPerte: readonly Reference[];
  readonly causesPerte: readonly Reference[];
  readonly unites: readonly Reference[];
  readonly lieux: readonly Lieu[];
  readonly cataloguesManquants: readonly string[];
}

/** État écrit d'une ligne de production (VF-13) : prévue, produite, servie. */
export type EtatProduction = "PREVU" | "PRODUIT" | "SERVI";

/** Production d'un mets à un repas : quantités en portions ; écart planifié / produit et son motif. */
export interface LigneProduction {
  readonly id: string;
  readonly typeRepasId: string;
  readonly recetteId: string;
  readonly nomMets: string;
  readonly planifiee: number;
  readonly produite: number | null;
  readonly servie: number | null;
  readonly ecartPourcentage: number | null;
  readonly motifEcart: string | null;
  readonly etat: EtatProduction;
  readonly saisiePar: string;
  readonly saisieLe: string;
}

/** Production d'un site pour un jour, tous repas confondus, et le seuil d'écart du tenant. */
export interface JourneeProduction {
  readonly siteId: string;
  readonly jour: string;
  readonly seuilEcartPourcentage: number;
  readonly productions: readonly LigneProduction[];
}

/** Mets du bottin : recette ayant une version active. */
export interface Mets {
  readonly id: string;
  readonly nom: string;
}

/** Denrée active du catalogue ; une perte de denrée se saisit dans son unité principale. */
export interface Denree {
  readonly id: string;
  readonly nom: string;
  readonly unitePrincipaleId: string;
}

/** Page d'une liste paginée côté serveur. */
export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
}

/** Surplus encore utilisable ; `reemploi` est l'état tenu par la production, le réemploi proposé se lit du menu (VF-19). */
export interface Surplus {
  readonly id: string;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly recetteId: string;
  readonly nomMets: string;
  readonly portions: number;
  readonly utiliserAuPlusTard: string;
  readonly lieuId: string;
  readonly nomLieu: string | null;
  readonly reemploi: string;
}

/** État du réemploi d'un surplus tel que le menu le propose (EF-48). */
export type EtatReemploi = "PROPOSE" | "ACCEPTE" | "REFUSE" | "AUCUN";

/**
 * Réemploi d'un surplus, lu du module menu par la couche anticorruption : repas daté proposé (jour du cycle, type de repas), ou
 * aucun réemploi et la date avant laquelle congeler.
 */
export interface ReemploiSurplus {
  readonly surplusId: string;
  readonly etat: EtatReemploi;
  readonly date: string | null;
  readonly jourCycle: number | null;
  readonly typeRepasId: string | null;
  readonly congelerAvant: string | null;
}

export type NatureObjetPerte = "METS" | "DENREE";

/** Perte en vigueur (historique en ajout seul : une perte corrigée est remplacée par sa correction). */
export interface Perte {
  readonly id: string;
  readonly jour: string;
  readonly typeRepasId: string | null;
  readonly objet: { readonly nature: NatureObjetPerte; readonly id: string; readonly nom: string };
  /** Portions du mets, ou quantité dans l'unité principale de la denrée (`uniteId`). */
  readonly quantite: number;
  readonly uniteId: string | null;
  readonly categorieId: string;
  readonly causeId: string;
  readonly lieuId: string | null;
  readonly commentaire: string | null;
  /** Valeur en dollars, rendue seulement à qui lit les coûts du site. */
  readonly valeur: number | null;
  readonly valeurPartielle: boolean;
  readonly depassementConfirme: boolean;
  readonly correction: { readonly perteId: string; readonly motif: string } | null;
  readonly saisieLe: string;
}

/** Paramètres de production du tenant, versionnés (ADR 0040). */
export interface ParametresProduction {
  readonly seuilEcartPourcentage: number;
  readonly dureeConservationSurplusJours: number;
  readonly version: number;
}

/** Saisie d'une ligne : les nombres restent des textes jusqu'à l'envoi (le serveur juge). */
export interface SaisieLigneProduction {
  readonly recetteId: string;
  readonly nomMets: string;
  readonly planifiee: string;
  readonly produite: string;
  readonly servie: string;
  readonly motifEcart: string;
}

/** Production d'un repas, enregistrée d'un seul envoi. */
export interface SaisieProductionRepas {
  readonly siteId: string;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly lignes: readonly SaisieLigneProduction[];
}

export interface NouveauSurplus {
  readonly siteId: string;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly recetteId: string;
  readonly portions: string;
  readonly utiliserAuPlusTard: string;
  readonly lieuId: string;
}

export interface NouvellePerte {
  readonly siteId: string;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly nature: string;
  readonly objetId: string;
  readonly quantite: string;
  readonly categorieId: string;
  readonly causeId: string;
  readonly lieuId: string;
  readonly commentaire: string;
  readonly confirmerDepassement: boolean;
}

/** Correction motivée d'une perte (écriture ajoutée, jamais une modification). */
export interface CorrectionPerte {
  readonly perteId: string;
  readonly quantite: string;
  readonly categorieId: string;
  readonly causeId: string;
  readonly motif: string;
  readonly confirmerDepassement: boolean;
}

export interface ReglageProduction {
  readonly seuilEcartPourcentage: string;
  readonly dureeConservationSurplusJours: string;
}
