/** Contrat JSON de l'API de synchronisation (docs/api/openapi.json) ; les champs absents arrivent `null`. */

export interface SiteSynchronisableDto {
  readonly id: string;
  readonly nom: string;
}

export interface PaquetSiteDto {
  readonly site: SiteSynchronisableDto;
  readonly validite: { readonly telechargeLe: string; readonly valideJusquau: string; readonly dureeHeures: number };
  readonly receptions: readonly {
    readonly commandeId: string; readonly numero: string; readonly numeroBonLivraison: string; readonly livreeLe: string;
    readonly version: number; readonly articles: readonly { readonly denreeId: string; readonly denreeNom: string;
      readonly format: string; readonly commandee: number; readonly livree: number | null;
      readonly annonce?: { readonly numeroAvis: string; readonly type: string; readonly quantite: number; readonly lot: string | null;
        readonly peremptionLe: string | null; readonly codeSubstitut: string | null } | null }[];
  }[];
  readonly motifsRetour: readonly { readonly id: string; readonly code: string; readonly libelles: Readonly<Record<string, string>> }[];
  readonly prise: {
    readonly id: string; readonly commenceeLe: string; readonly lignes: readonly { readonly denreeId: string;
      readonly denreeNom: string; readonly uniteId: string; readonly quantite: number | null; readonly compteeLe: string | null }[];
  } | null;
  readonly lieux: readonly { readonly id: string; readonly nom: string }[] | null;
  readonly production: {
    readonly jour: string; readonly seuilEcartPourcentage: number;
    readonly typesRepas: readonly { readonly id: string; readonly code: string; readonly libelles: Readonly<Record<string, string>> }[];
    readonly productions: readonly { readonly typeRepasId: string; readonly recetteId: string; readonly nomMets: string;
      readonly planifiee: number; readonly produite: number | null; readonly servie: number | null; readonly saisieLe: string }[];
  } | null;
  readonly congelation: {
    readonly durees: readonly { readonly id: string; readonly code: string }[];
    readonly congelables: readonly { readonly surplusId: string; readonly nomMets: string; readonly jour: string;
      readonly portions: number }[];
    readonly auCongelateur: readonly { readonly congelationId: string; readonly nom: string; readonly restantes: number;
      readonly utiliserAuPlusTard: string | null; readonly nomLieu: string | null }[];
  } | null;
  readonly denreesLot: readonly { readonly denreeId: string; readonly nom: string; readonly uniteId: string }[] | null;
}

export interface ResultatSynchronisationDto {
  readonly operationId: string;
  readonly statut: string;
  readonly code: string | null;
  readonly version: number | null;
  readonly conflit: { readonly auteur: string | null; readonly modifieLe: string } | null;
}
