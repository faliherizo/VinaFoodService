/**
 * Rapport produit (EF-13 à EF-16) : coût des portions servies ou valeur figée des pertes (VF-24) ; achats reçus, valeur de
 * l'inventaire ou coût par convive (VF-51).
 */
export type TypeRapport = "SERVI" | "PERTES" | "ACHATS" | "VALEUR_INVENTAIRE" | "COUT_CONVIVE";

/** Périodicités du logiciel (invariants du domaine, EF-13) : la période est celle qui contient le jour choisi. */
export type Periodicite = "QUOTIDIENNE" | "HEBDOMADAIRE" | "MENSUELLE" | "TRIMESTRIELLE" | "ANNUELLE";

/**
 * Axe de consolidation (EF-14) ; « ORGANISATION » n'est offert qu'à qui lit tout le tenant ; « CAUSE » et « CATEGORIE » (EF-50, VF-98)
 * ne valent que pour les pertes.
 */
export type Axe = "RECETTE" | "MENU" | "SITE" | "PRESTATAIRE" | "ORGANISATION" | "FOURNISSEUR" | "FAMILLE" | "CAUSE" | "CATEGORIE";

/** Site de la portée de l'utilisateur. */
export interface SitePilotage {
  readonly id: string;
  readonly nom: string;
}

/** Ce que l'utilisateur peut demander : ses sites, et les choix que le serveur lui offre. */
export interface ReferencesPilotage {
  readonly sites: readonly SitePilotage[];
  readonly organisationEntiere: boolean;
  readonly rapports: readonly TypeRapport[];
  readonly periodicites: readonly Periodicite[];
  readonly axes: readonly Axe[];
  /** Axes que chaque rapport admet, parmi ceux offerts (VF-51) : un achat n'a pas de menu, une valeur de site pas de recette. */
  readonly axesParRapport: Readonly<Record<TypeRapport, readonly Axe[]>>;
}

/** Paramètres d'un rapport ; `periodeB` et `siteId` vides : sans comparaison, tous les sites de la portée. */
export interface ParametresRapport {
  readonly rapport: TypeRapport;
  readonly periodicite: Periodicite;
  readonly periodeA: string;
  readonly periodeB: string;
  readonly axe: Axe;
  readonly siteId: string;
}

/** Période calendaire, bornes incluses (dates ISO). */
export interface Periode {
  readonly debut: string;
  readonly fin: string;
}

/** Décomposition de l'écart (EF-16) : prix + ingrédients + recettes = écart. */
export interface Attribution {
  readonly prix: number;
  readonly ingredients: number;
  readonly recettes: number;
}

/** Ligne consolidée ; `libelle` nul : la ligne de l'organisation, « sans repas » ou « sans prestataire » selon l'axe. */
export interface LigneRapport {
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
  readonly attribution: Attribution | null;
}

export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
}

/** Facteurs publiés du rapport (ADR 0104) : dates de référence et ce qui n'a pu être chiffré. */
export interface Explication {
  readonly methode: string;
  readonly dateReferenceA: string;
  readonly dateReferenceB: string | null;
  readonly metsNonChiffres: number;
  readonly pertesNonValorisees: number;
  /** Repas dont la production est exclue des calculs par le traitement d'une anomalie (VF-39 ; EF-63). */
  readonly repasExclus: number;
  /** Jours de site comptés en présences prévues faute de présences réelles (coût par convive, VF-51, ADR 0179). */
  readonly joursPresencesPrevues: number;
  /** Tranches de prestataire lues avec attribution des faits au prestataire de leur date ; 0 sans attribution (VF-98, ADR 0207). */
  readonly tranches: number;
}

export interface RapportCouts {
  readonly rapport: TypeRapport;
  readonly periodicite: Periodicite;
  readonly axe: Axe;
  readonly periodeA: Periode;
  readonly periodeB: Periode | null;
  readonly total: LigneRapport;
  readonly lignes: PageListe<LigneRapport>;
  readonly explication: Explication;
}

/** Point de l'évolution dans le temps (EF-16). */
export interface PointEvolution {
  readonly debut: string;
  readonly fin: string;
  readonly montant: number;
  readonly quantite: number;
  readonly coutUnitaire: number | null;
  readonly partiel: boolean;
}

export interface EvolutionCouts {
  readonly rapport: TypeRapport;
  readonly periodicite: Periodicite;
  readonly points: readonly PointEvolution[];
}

export type FormatExport = "csv" | "pdf";
