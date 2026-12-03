/**
 * Catégorie proposée par la plateforme (MT-08 b et c) : famille (clinique, surveillance, administrative, audit), protégée si toujours
 * archivée et disposée seulement sur approbation, bornes de la durée active en jours.
 */
export interface CategorieRetention {
  readonly nom: string;
  readonly famille: string;
  readonly estProtegee: boolean;
  readonly minimum: number;
  readonly maximum: number;
}

/** Durées actives et d'archivage fixées par le tenant, catégories proposées et bornes de la durée d'archivage. */
export interface DureesRetention {
  readonly durees: Readonly<Record<string, number>>;
  readonly archivages: Readonly<Record<string, number>>;
  readonly categories: readonly CategorieRetention[];
  readonly archivageMinimum: number;
  readonly archivageMaximum: number;
}

/** Opération consignée : catégorie, famille, opération (archivage, destruction, disposition), date limite, volume, moment, auteur. */
export interface PurgeConsignee {
  readonly id: string;
  readonly categorie: string;
  readonly famille: string;
  readonly operation: string;
  readonly avant: string;
  readonly detruites: number;
  readonly executeeLe: string;
  readonly acteur: string;
}

/** Demande de disposition (MT-08 c) : approuvée une seule fois, par une autre personne que le demandeur. */
export interface Disposition {
  readonly id: string;
  readonly categorie: string;
  readonly famille: string;
  readonly demandeePar: string;
  readonly demandeeLe: string;
  readonly approuveePar: string | null;
  readonly approuveeLe: string | null;
  readonly volume: number | null;
}

/** Document de l'archive (sans contenu). */
export interface DocumentArchive {
  readonly id: string;
  readonly famille: string;
  readonly categorie: string;
  readonly sourceId: string;
  readonly referenceLe: string;
  readonly archiveLe: string;
}

/** Document de l'archive et son contenu, en texte JSON tel qu'archivé. */
export interface ContenuArchive {
  readonly document: DocumentArchive;
  readonly contenu: string;
}

/** Page d'une liste paginée côté serveur. */
export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export type PagePurges = PageListe<PurgeConsignee>;

/**
 * Durées saisies : un champ vide retire la durée ; une saisie non numérique devient NaN, envoyé comme null, que le serveur refuse
 * sur son champ.
 */
export function dureesSaisies(saisies: Readonly<Record<string, string>>): Record<string, number> {
  return Object.fromEntries(Object.entries(saisies).filter(([, texte]) => texte.trim() !== "")
    .map(([categorie, texte]) => [categorie, Number(texte.trim())]));
}
