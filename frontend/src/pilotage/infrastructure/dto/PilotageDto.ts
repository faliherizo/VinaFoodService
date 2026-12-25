/** Formes rendues par l'API du pilotage (VF-24) ; les collections peuvent être absentes, les nombres nuls. */
export interface ReferencesPilotageDto {
  readonly sites?: readonly { readonly id: string; readonly nom: string | null }[];
  readonly organisationEntiere: boolean;
  readonly rapports?: readonly string[];
  readonly periodicites?: readonly string[];
  readonly axes?: readonly string[];
  readonly axesParRapport?: Readonly<Record<string, readonly string[]>>;
}

export interface PeriodeDto {
  readonly debut: string;
  readonly fin: string;
}

export interface LigneRapportDto {
  readonly cle: string | null;
  readonly libelle: string | null;
  readonly montantA: number;
  readonly montantB: number | null;
  readonly ecart: number | null;
  readonly ecartPourcentage: number | null;
  readonly quantiteA: number;
  readonly quantiteB: number | null;
  readonly coutUnitaireA: number | null;
  readonly coutUnitaireB: number | null;
  readonly ecartMoyenne: number | null;
  readonly partielA: boolean;
  readonly partielB: boolean;
  readonly attribution: { readonly prix: number; readonly ingredients: number; readonly recettes: number } | null;
}

export interface RapportCoutsDto {
  readonly rapport: string;
  readonly periodicite: string;
  readonly axe: string;
  readonly periodeA: PeriodeDto;
  readonly periodeB: PeriodeDto | null;
  readonly total: LigneRapportDto;
  readonly lignes: {
    readonly elements?: readonly LigneRapportDto[];
    readonly page: number;
    readonly taille: number;
    readonly total: number;
    readonly totalPages?: number;
  };
  readonly explication: {
    readonly methode: string;
    readonly dateReferenceA: string;
    readonly dateReferenceB: string | null;
    readonly metsNonChiffres: number;
    readonly pertesNonValorisees: number;
    readonly repasExclus?: number;
    readonly joursPresencesPrevues?: number;
    readonly tranches?: number;
  };
}

export interface EvolutionCoutsDto {
  readonly rapport: string;
  readonly periodicite: string;
  readonly points?: readonly {
    readonly debut: string;
    readonly fin: string;
    readonly montant: number;
    readonly quantite: number;
    readonly coutUnitaire: number | null;
    readonly partiel: boolean;
  }[];
}

/** Tableau de bord d'un profil (VF-25) ; les collections peuvent être absentes, les valeurs nulles. */
export interface IndicateurTableauDto {
  readonly code: string;
  readonly unite: string;
  readonly horizon: string;
  readonly etat: string;
  readonly motif: string | null;
  readonly periode: PeriodeDto;
  readonly periodeComparee: PeriodeDto | null;
  readonly nombreSites: number;
  readonly valeur: number | null;
  readonly valeurComparee: number | null;
  readonly partiel: boolean;
  readonly facteurs?: readonly { readonly code: string; readonly valeur: number }[];
  readonly parSite?: readonly { readonly siteId: string; readonly nom: string | null; readonly valeur: number }[];
  readonly devise?: string | null;
}

export interface TableauDeBordPilotageDto {
  readonly profil: string | null;
  readonly profils?: readonly string[];
  readonly periode: PeriodeDto;
  readonly periodeComparee: PeriodeDto | null;
  readonly siteId: string | null;
  readonly sites?: readonly { readonly id: string; readonly nom: string | null }[];
  readonly indicateurs?: readonly IndicateurTableauDto[];
  readonly composition?: string | null;
}
