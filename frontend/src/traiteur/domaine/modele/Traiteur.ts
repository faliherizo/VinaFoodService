import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** États d'une demande de traiteur (EF-57) : invariants du domaine, écrits à l'écran (jamais la seule couleur). */
export type EtatDemande = "SOUMISE" | "PRECISION_DEMANDEE" | "ACCEPTEE" | "REFUSEE" | "SERVIE" | "ANNULEE";

/** Décision du chef sur une demande soumise. */
export type Decision = "ACCEPTER" | "REFUSER" | "DEMANDER_PRECISION";

/** Nature d'une ligne proposée : un mets du bottin (en portions) ou une denrée du catalogue (dans son unité principale). */
export type NatureArticle = "METS" | "DENREE";

/** Valeur d'un catalogue désigné par le tenant (ADR 0005) ; une valeur retirée reste lisible, jamais proposée à la saisie. */
export interface Reference {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly estEnVigueur: boolean;
}

/** Site ouvert de la portée de l'utilisateur. */
export interface SiteTraiteur {
  readonly id: string;
  readonly nom: string;
}

/**
 * Types de traiteur et unités du tenant, sites de la portée, délai minimal, avis au résident par courriel offert ou non (ADR 0171)
 * et rôles de catalogue non désignés.
 */
export interface ReferencesTraiteur {
  readonly typesTraiteur: readonly Reference[];
  readonly unites: readonly Reference[];
  readonly sites: readonly SiteTraiteur[];
  readonly delaiMinimalHeures: number;
  readonly avisCourrielResident: boolean;
  readonly cataloguesManquants: readonly string[];
}

/** Détails saisis par le résident, tels quels : le serveur nomme chaque champ à corriger. */
export interface SaisieDemande {
  readonly typeTraiteurId: string;
  readonly date: string;
  readonly heure: string;
  readonly personnes: string;
  readonly lieu: string;
  readonly restrictions: string;
  readonly remarques: string;
  /** Adresse où être avisé de l'état de la demande (facultative) et consentement explicite (ADR 0171). */
  readonly courrielAvis: string;
  readonly consentementAvis: boolean;
}

/** Nouvelle demande : le site, puis les détails. */
export interface NouvelleDemande extends SaisieDemande {
  readonly siteId: string;
}

/** Une demande du résident, vue dans « Mes demandes ». */
export interface MaDemande {
  readonly id: string;
  readonly siteId: string;
  readonly nomSite: string;
  readonly typeTraiteurId: string;
  readonly date: string;
  readonly heure: string;
  readonly personnes: number;
  readonly lieu: string;
  readonly restrictions: string | null;
  readonly remarques: string | null;
  readonly etat: EtatDemande;
  /** Dernier message du chef : motif d'un refus, précision demandée, message d'acceptation. */
  readonly message: string | null;
  readonly demandeeLe: string;
  /** Adresse où le résident est avisé ; nulle s'il n'en a pas donné ou si la demande est finale. */
  readonly courrielAvis: string | null;
}

/** Une demande d'un site, vue dans le tableau d'examen. */
export interface DemandeAExaminer {
  readonly id: string;
  readonly typeTraiteurId: string;
  readonly date: string;
  readonly heure: string;
  readonly personnes: number;
  /** Nom affiché du demandeur ; nul si son compte n'existe plus. */
  readonly demandeur: string | null;
  readonly etat: EtatDemande;
  readonly demandeeLe: string;
  /** Le résident est-il avisé par courriel ? Jamais son adresse. */
  readonly avisCourriel: boolean;
}

/** Ligne de la proposition retenue à l'acceptation. */
export interface LigneProposee {
  readonly nature: NatureArticle;
  readonly objetId: string;
  readonly nom: string;
  readonly quantite: number;
  readonly uniteId: string | null;
}

/** Ligne de la proposition en cours de saisie : la quantité reste telle que saisie. */
export interface LignePropositionSaisie {
  readonly nature: NatureArticle;
  readonly objetId: string;
  readonly nom: string;
  readonly quantite: string;
  readonly uniteId: string | null;
}

/** Étape du cycle de vie d'une demande. */
export interface EtapeDemande {
  readonly etat: EtatDemande;
  readonly le: string;
  readonly message: string | null;
}

/** Coût estimé d'une proposition ; montant nul sans la permission de lire les coûts du site. */
export interface CoutEstime {
  readonly montant: number | null;
  readonly estPartiel: boolean;
}

/** Détail d'une demande pour l'examen : coût figé à l'acceptation, historique des étapes. */
export interface DetailDemande {
  readonly id: string;
  readonly siteId: string;
  readonly typeTraiteurId: string;
  readonly date: string;
  readonly heure: string;
  readonly personnes: number;
  readonly lieu: string;
  readonly restrictions: string | null;
  readonly remarques: string | null;
  readonly etat: EtatDemande;
  readonly demandeur: string | null;
  readonly demandeeLe: string;
  readonly message: string | null;
  readonly proposition: readonly LigneProposee[];
  readonly coutEstime: CoutEstime | null;
  readonly historique: readonly EtapeDemande[];
  /** Le résident est-il avisé par courriel ? Jamais son adresse. */
  readonly avisCourriel: boolean;
  /** Coût de revient établi au service (ADR 0176) ; nul tant que la demande n'est pas servie. */
  readonly coutService: CoutService | null;
}

/** Catégorie budgétaire où le coût d'un service servi est imputé (ADR 0176) ; AUCUNE : rien n'est imputé. */
export type CategorieImputation = "CONSOMMATION" | "ENGAGEMENT" | "AUCUNE";

/**
 * Coût de revient d'un service servi : valeur des sorties d'inventaire plus le forfait par personne du type, et la référence de
 * l'imputation au budget du site. Les montants sont nuls sans la permission de lire les coûts du site.
 */
export interface CoutService {
  readonly reference: string;
  readonly categorie: CategorieImputation;
  readonly etabliLe: string;
  readonly valeurSorties: number | null;
  readonly forfaitParPersonne: number | null;
  readonly personnes: number | null;
  readonly montant: number | null;
}

/** Décision du chef : message (requis pour un refus ou une précision), proposition (pour une acceptation). */
export interface DecisionDemande {
  readonly demandeId: string;
  readonly decision: Decision;
  readonly message: string;
  readonly proposition: readonly LignePropositionSaisie[];
}

/** Proposition à chiffrer au site et à la date de la demande. */
export interface DemandeEstimation {
  readonly siteId: string;
  readonly date: string;
  readonly proposition: readonly LignePropositionSaisie[];
}

export interface Mets {
  readonly id: string;
  readonly nom: string;
}

export interface Denree {
  readonly id: string;
  readonly nom: string;
  readonly unitePrincipaleId: string;
}

/** Page d'une liste paginée par le serveur. */
export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

/** Paramètres du service de traiteur du tenant, versionnés (ADR 0040). */
export interface ParametresTraiteur {
  readonly delaiMinimalHeures: number;
  readonly avisCourrielResident: boolean;
  readonly version: number;
}

/** Forfait par personne d'un type de traiteur, ajouté à la valeur des sorties d'inventaire. */
export interface ForfaitTraiteur {
  readonly typeTraiteurId: string;
  readonly montantParPersonne: number;
}

/** Imputation au budget des services servis (ADR 0176), versionnée. */
export interface ImputationTraiteur {
  readonly categorie: CategorieImputation;
  readonly forfaits: readonly ForfaitTraiteur[];
  readonly version: number;
}

/** Forfait saisi : le montant reste tel que saisi, le serveur nomme l'erreur. */
export interface SaisieForfaitTraiteur {
  readonly typeTraiteurId: string;
  readonly montantParPersonne: string;
}

/** Imputation saisie : un forfait par type en vigueur ; vide, il vaut 0. */
export interface SaisieImputationTraiteur {
  readonly categorie: CategorieImputation;
  readonly forfaits: readonly SaisieForfaitTraiteur[];
}

/** Paramètres saisis : le délai reste tel que saisi, le serveur nomme l'erreur. */
export interface SaisieParametresTraiteur {
  readonly delaiMinimalHeures: string;
  readonly avisCourrielResident: boolean;
}
