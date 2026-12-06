/** Formes JSON de l'API des commandes (docs/api/openapi.json) ; les champs facultatifs sont tolérés absents. */
export interface SiteDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

export interface ReferenceDto {
  readonly id: string;
  readonly code: string;
  readonly libelles?: Readonly<Record<string, string>> | null;
}

export interface ReferencesRecetteDto {
  readonly unites?: readonly ReferenceDto[] | null;
}

export interface FournisseurDto {
  readonly id: string;
  readonly nom?: string | null;
}

export interface CommandeDto {
  readonly id: string;
  readonly numero: string;
  readonly siteId: string;
  readonly site?: string | null;
  readonly fournisseurId: string;
  readonly fournisseur?: string | null;
  readonly livraisonLe: string;
  readonly etat: string;
  readonly montant: number;
  readonly lignes: number;
}

export interface PageCommandesDto {
  readonly elements: readonly CommandeDto[];
  readonly page: number;
  readonly totalPages: number;
}

export interface ActeDto {
  readonly par: string;
  readonly le: string;
}

export interface LigneCommandeDto {
  readonly denreeId: string;
  readonly denree?: string | null;
  readonly uniteId: string;
  readonly articleId: string;
  readonly codeProduit: string;
  readonly format?: string | null;
  readonly facteur: number;
  readonly besoinMenus: number;
  readonly stock: number;
  readonly enAttente: number;
  readonly net: number;
  readonly proposee: number;
  readonly quantite: number;
  readonly prix: number;
  readonly montant: number;
}

export interface CommandeDetailDto {
  readonly commande: CommandeDto;
  readonly du: string;
  readonly au: string;
  readonly version: number;
  readonly preparation: ActeDto;
  readonly soumission?: ActeDto | null;
  readonly decision?: ActeDto | null;
  readonly commentaire?: string | null;
  readonly envoyeeLe?: string | null;
  readonly lignes?: readonly LigneCommandeDto[] | null;
}

export interface CommandePrepareeDto {
  readonly id: string;
  readonly numero: string;
}

export interface CanalDto {
  readonly courriel?: string | null;
  readonly version: number;
}
