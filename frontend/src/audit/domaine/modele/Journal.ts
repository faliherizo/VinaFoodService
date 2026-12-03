/** Entrée du journal de configuration (MT-05) : qui, quand, quoi, version de l'objet, contenu soumis et chaînage. */
export interface EntreeJournal {
  readonly rang: number;
  readonly horodatage: string;
  readonly acteur: string;
  readonly domaine: string;
  readonly objet: string;
  readonly version: number;
  readonly contenu: Readonly<Record<string, string>>;
  readonly empreinte: string;
}

export type NatureEcart = "AJOUT" | "RETRAIT" | "MODIFICATION";

export interface Ecart {
  readonly chemin: string;
  readonly nature: NatureEcart;
  readonly avant: string | null;
  readonly apres: string | null;
}

export interface VersionJournal {
  readonly entree: EntreeJournal;
  readonly ecarts: readonly Ecart[];
}

export interface VerificationChaine {
  readonly estIntegre: boolean;
  readonly entrees: number;
  readonly premierRangAltere: number | null;
}

/** Filtres saisis : une valeur vide n'est pas envoyée. */
export interface CriteresJournal {
  readonly famille: string;
  readonly acteur: string;
  readonly debut: string;
  readonly fin: string;
}

export interface DemandeExportJournal {
  readonly debut: string;
  readonly fin: string;
  readonly format: string;
}

export interface Page<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

/** Famille d'un domaine « module.famille.action » : ce qui regroupe les versions d'un même objet. */
export function familleDe(domaine: string): string {
  return domaine.slice(0, domaine.lastIndexOf("."));
}
