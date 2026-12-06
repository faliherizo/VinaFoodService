/** Auteur d'une saisie : son nom si le lecteur peut l'identifier, sinon ses seuls rôles (EF-62, ADR 0156). */
export interface AuteurSaisie {
  readonly nom: string | null;
  readonly roles: readonly string[];
}

/** Trace du journal des saisies : nature, donnée saisie, site, jour concerné, valeur, contenu, instant et auteur. */
export interface TraceSaisie {
  readonly id: string;
  readonly nature: string;
  readonly objet: string;
  readonly siteId: string | null;
  readonly jour: string | null;
  readonly valeur: number | null;
  readonly contenu: Readonly<Record<string, string>>;
  readonly saisieLe: string;
  readonly auteur: AuteurSaisie;
}

/** Filtres du journal des saisies ; une valeur vide ne filtre pas. */
export interface CriteresSaisies {
  readonly nature: string;
  readonly objet: string;
  readonly debut: string;
  readonly fin: string;
}
