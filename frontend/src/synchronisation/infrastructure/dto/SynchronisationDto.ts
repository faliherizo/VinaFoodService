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
      readonly format: string; readonly commandee: number; readonly livree: number | null }[];
  }[];
  readonly motifsRetour: readonly { readonly id: string; readonly code: string; readonly libelles: Readonly<Record<string, string>> }[];
  readonly prise: {
    readonly id: string; readonly commenceeLe: string; readonly lignes: readonly { readonly denreeId: string;
      readonly denreeNom: string; readonly uniteId: string; readonly quantite: number | null; readonly compteeLe: string | null }[];
  } | null;
}

export interface ResultatSynchronisationDto {
  readonly operationId: string;
  readonly statut: string;
  readonly code: string | null;
  readonly version: number | null;
  readonly conflit: { readonly auteur: string | null; readonly modifieLe: string } | null;
}
