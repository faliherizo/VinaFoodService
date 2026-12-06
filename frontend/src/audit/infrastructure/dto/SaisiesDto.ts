export interface TraceSaisieDto {
  readonly id: string;
  readonly nature: string;
  readonly objet: string;
  readonly siteId?: string | null;
  readonly jour?: string | null;
  readonly valeur?: number | null;
  readonly contenu: Readonly<Record<string, string>>;
  readonly saisieLe: string;
  readonly auteur: { readonly nom?: string | null; readonly roles: readonly string[] };
}
