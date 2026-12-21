/** Colonne d'un gabarit de reprise : nom dans l'en-tête fr-CA et en-CA ; une colonne obligatoire ne peut rester vide. */
export interface ColonneGabarit {
  readonly nomFr: string;
  readonly nomEn: string;
  readonly obligatoire: boolean;
}

/**
 * Type de données repris (VF-29, EF-59) : publié par le module qui l'écrit (denrées, prix, recettes…) ; le client n'en nomme
 * aucun et affiche ceux que l'API rend.
 */
export interface TypeReprise {
  readonly type: string;
  readonly colonnes: readonly ColonneGabarit[];
  readonly cleNaturelle: string;
  /** Le dépôt accepte une date d'ouverture (VF-64, inventaire d'ouverture). */
  readonly accepteDateOuverture: boolean;
}

/** État d'un lot : validé (avec ou sans erreurs) avant toute application, appliqué ensuite, rejeté si aucune ligne n'est reprise. */
export type EtatLot = "VALIDE" | "VALIDE_AVEC_ERREURS" | "REJETE" | "APPLIQUE";

export const STATUTS_LIGNE = ["A_APPLIQUER", "INCHANGEE", "APPLIQUEE", "REJETEE"] as const;

/** Verdict d'une ligne : à appliquer, déjà présente (clé naturelle existante), appliquée ou rejetée. */
export type StatutLigne = (typeof STATUTS_LIGNE)[number];

export interface CompteursLot {
  readonly total: number;
  readonly aAppliquer: number;
  readonly inchangees: number;
  readonly appliquees: number;
  readonly rejetees: number;
}

/** Lot de reprise : fichier déposé, validé ligne par ligne sans rien écrire, puis appliqué ou rejoué sur sa version lue. */
export interface LotReprise {
  readonly id: string;
  readonly numero: number;
  readonly type: string;
  readonly activer: boolean;
  /** Date d'ouverture saisie (AAAA-MM-JJ) ; nulle : le jour de l'application. */
  readonly dateOuverture: string | null;
  readonly etat: EtatLot;
  readonly lignes: CompteursLot;
  readonly deposeLe: string;
  readonly appliqueLe: string | null;
  readonly applications: number;
  readonly version: number;
}

/** Erreur d'une ligne : colonne fautive (nom fr-CA du gabarit ; nulle pour la ligne entière) et code stable à traduire. */
export interface ErreurLigne {
  readonly colonne: string | null;
  readonly code: string;
}

export interface LigneLot {
  readonly numero: number;
  readonly statut: StatutLigne;
  readonly cle: string;
  readonly erreurs: readonly ErreurLigne[];
}

export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

/** Dépôt d'un lot : type, activation des recettes reprises (type recettes seulement), date d'ouverture (type daté) et fichier CSV du gabarit. */
export interface NouveauLot {
  readonly type: string;
  readonly activer: boolean;
  /** Vide : non saisie. */
  readonly dateOuverture: string;
  readonly fichier: Blob;
}

/** Borne du serveur (1 Mio) : un fichier plus lourd n'est pas envoyé. */
export const TAILLE_MAXIMALE_FICHIER = 1_048_576;
