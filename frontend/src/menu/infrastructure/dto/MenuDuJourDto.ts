/** Contrat `GET /api/v1/menu/menu-du-jour` (VF-42) ; listes et objets facultatifs tolérés à la lecture. */
export interface MenuDuJourDto {
  readonly site?: SiteMenuDuJourDto | null;
  readonly sites?: readonly SiteMenuDuJourDto[] | null;
  readonly jour?: string | null;
  readonly aujourdhui?: string | null;
  readonly precedent?: string | null;
  readonly suivant?: string | null;
  readonly publie: boolean;
  readonly repas?: readonly RepasDuJourDto[] | null;
}

export interface SiteMenuDuJourDto {
  readonly id: string;
  readonly nom: string;
}

export interface RepasDuJourDto {
  readonly typeRepasId: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly mets?: readonly MetsDuJourDto[] | null;
}

export interface MetsDuJourDto {
  readonly recetteId: string;
  readonly nom: string;
  readonly typePlat?: { readonly id: string; readonly libelles: Readonly<Record<string, string>> } | null;
  readonly allergenes?: readonly { readonly id: string; readonly libelles: Readonly<Record<string, string>>; readonly presence: string }[] | null;
}
