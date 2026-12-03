/** Bloc d'un complément d'aide (MT-11, H-3) : paragraphe de texte ou lien, jamais de HTML. */
export type BlocAide =
  | { readonly type: "PARAGRAPHE"; readonly texte: string }
  | { readonly type: "LIEN"; readonly libelle: string; readonly adresse: string };

/** Complément d'aide d'un écran, propre à l'organisation : blocs par langue (fr-CA toujours présent). */
export interface ComplementAide {
  readonly cle: string;
  readonly blocs: Readonly<Record<string, readonly BlocAide[]>>;
}

/** Langues proposées pour un complément ; fr-CA est la référence. */
export const LANGUES_AIDE = ["fr-CA", "en-CA"] as const;
export type LangueAide = (typeof LANGUES_AIDE)[number];
