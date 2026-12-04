import type { Installation } from "./Installation";

/** Nature d'une organisation partenaire, valeur du domaine (ADR 0101) : elle décide si l'organisation dessert des sites. */
export type NaturePartenaire = "PRESTATAIRE" | "FOURNISSEUR";

export const NATURES_PARTENAIRE: readonly NaturePartenaire[] = ["PRESTATAIRE", "FOURNISSEUR"];

/** Organisation qui travaille pour le donneur d'ordre (VF-01b). */
export interface Partenaire {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly nature: NaturePartenaire;
  readonly numeroExterne: string | null;
}

/** Valeurs saisies à l'inscription ; une chaîne vide signifie « non renseigné ». */
export interface NouveauPartenaire {
  readonly code: string;
  readonly nom: string;
  readonly nature: string;
  readonly numeroExterne: string;
}

/** État d'une affectation au jour de la lecture, calculé par le serveur. */
export type EtatAffectation = "A_VENIR" | "EN_COURS" | "TERMINEE";

export const ETATS_AFFECTATION: readonly EtatAffectation[] = ["A_VENIR", "EN_COURS", "TERMINEE"];

/**
 * Période pendant laquelle un prestataire dessert un site : début inclus, fin exclue (null : sans fin prévue). Ouverte tant
 * qu'aucune fin n'est fixée : seule une affectation ouverte se termine.
 */
export interface Affectation {
  readonly id: string;
  readonly installationId: string;
  readonly debut: string;
  readonly fin: string | null;
  readonly etat: EtatAffectation;
  readonly estOuverte: boolean;
}

/** Valeurs saisies pour affecter un prestataire ; une chaîne vide signifie « non renseigné ». */
export interface NouvelleAffectation {
  readonly installationId: string;
  readonly debut: string;
  readonly fin: string;
}

/** Seul un prestataire s'affecte à un site ; un fournisseur livre des denrées sans desservir de site. */
export function dessertDesSites(partenaire: Partenaire): boolean {
  return partenaire.nature === "PRESTATAIRE";
}

/** Une affectation se termine une seule fois : celle dont la fin est déjà fixée ne se termine plus. */
export function peutEtreTerminee(affectation: Affectation): boolean {
  return affectation.estOuverte;
}

/**
 * Sites proposés à une affectation : ceux actifs aujourd'hui. Le serveur juge l'activité au premier jour de l'affectation et
 * refuse un site inactif ce jour-là (422) ; l'aide du champ le dit.
 */
export function sitesAffectables(installations: readonly Installation[]): readonly Installation[] {
  return installations.filter((installation) => installation.estActive);
}

/** Partenaires d'une nature, dans l'ordre reçu (trié par code par l'API). */
export function deNature(partenaires: readonly Partenaire[], nature: NaturePartenaire): readonly Partenaire[] {
  return partenaires.filter((partenaire) => partenaire.nature === nature);
}
