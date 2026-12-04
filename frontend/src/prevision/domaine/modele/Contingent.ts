/** Cédule d'un contingent sur un site : tant de jours présents, tant de jours absents, à partir de la première arrivée. */
export interface Cedule {
  readonly id: string;
  readonly siteId: string;
  readonly joursPresents: number;
  readonly joursAbsents: number;
  readonly premiereArrivee: string;
}

/** Groupe de travailleurs (jamais une personne) : nom, effectif et cédules. */
export interface Contingent {
  readonly id: string;
  readonly nom: string;
  readonly effectif: number;
  readonly cedules: readonly Cedule[];
}

/** Site du tenant, tel que lu pour choisir où s'applique une cédule. */
export interface Site {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly estActif: boolean;
}

/** Saisie d'un contingent ; l'effectif reste un texte : le serveur seul le juge (entier de 1 à 100 000). */
export interface NouveauContingent {
  readonly nom: string;
  readonly effectif: string;
}

/** Saisie d'une cédule ; les nombres restent des textes jusqu'à l'envoi. */
export interface NouvelleCedule {
  readonly siteId: string;
  readonly joursPresents: string;
  readonly joursAbsents: string;
  readonly premiereArrivee: string;
}

/** Rotation lue comme sur le terrain : « 14-7 » (jours présents, jours absents). */
export function rotation(cedule: Pick<Cedule, "joursPresents" | "joursAbsents">): string {
  return `${String(cedule.joursPresents)}-${String(cedule.joursAbsents)}`;
}
