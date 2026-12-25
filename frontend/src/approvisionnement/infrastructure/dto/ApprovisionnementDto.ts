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
  readonly statut?: string | null;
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
  readonly avenant?: number | null;
  readonly confirmation?: (ActeDto & { readonly origine: string }) | null;
  readonly annulation?: (ActeDto & { readonly motif: string }) | null;
  readonly echecsEnvoi?: readonly EchecEnvoiDto[] | null;
  readonly avenants?: readonly AvenantDto[] | null;
}

/** Échec définitif de l'envoi par un canal (VF-92). */
export interface EchecEnvoiDto {
  readonly canal: string;
  readonly le: string;
}

export interface AvenantDto {
  readonly numero: number;
  readonly motif: string;
  readonly par: string;
  readonly le: string;
  readonly lignes?: readonly { readonly denreeId: string; readonly denree?: string | null; readonly avant: number;
    readonly apres: number }[] | null;
}

export interface AvenantEtabliDto {
  readonly numero: number;
}

export interface CommandePrepareeDto {
  readonly id: string;
  readonly numero: string;
}

export interface CanalDto {
  readonly courriel?: string | null;
  readonly version: number;
}

export interface ReceptionResumeDto {
  readonly commande: CommandeDto;
  readonly etatReception: string;
}

export interface PageReceptionsDto {
  readonly elements: readonly ReceptionResumeDto[];
  readonly page: number;
  readonly totalPages: number;
}

export interface MotifRetourDto {
  readonly id: string;
  readonly code: string;
  readonly libelles?: Readonly<Record<string, string>> | null;
  readonly estEnVigueur: boolean;
}

export interface ReferencesReceptionDto {
  readonly motifsRetour?: readonly MotifRetourDto[] | null;
}

export interface ProduitSubstitueDto {
  readonly denreeId: string;
  readonly denree?: string | null;
  readonly articleId: string;
  readonly codeProduit: string;
  readonly format?: string | null;
  readonly facteur: number;
  readonly uniteId: string;
  readonly prixConvenu: number;
}

export interface EcartSubstitutionDto {
  readonly prixCommande: number;
  readonly prixSubstitut: number;
  readonly ecartPrix: number;
  readonly facteurCommande: number;
  readonly facteurSubstitut: number;
  readonly prixUnitaireCommande: number;
  readonly prixUnitaireSubstitut: number;
}

export interface SubstitutionReceptionDto {
  readonly description: string;
  readonly prix?: number | null;
  readonly estAcceptee: boolean;
  readonly produit?: ProduitSubstitueDto | null;
  readonly ecart?: EcartSubstitutionDto | null;
}

export interface PhotoConstatDto {
  readonly id: string;
  readonly typeMedia: string;
  readonly taille: number;
  readonly deposeeLe: string;
}

export interface LivraisonPrecedenteDto {
  readonly rang: number;
  readonly numeroBonLivraison: string;
  readonly livreeLe: string;
  readonly attestee?: ActeDto | null;
}

export interface SoldeReliquatDto {
  readonly motif: string;
  readonly par: string;
  readonly le: string;
}

export interface LieuStockageDto {
  readonly id: string;
  readonly code: string;
  readonly nom?: string | null;
}

export interface LieuxReceptionDto {
  readonly lieux?: readonly LieuStockageDto[] | null;
}

export interface SubstitutDto {
  readonly articleId: string;
  readonly denreeId: string;
  readonly denree?: string | null;
  readonly uniteId: string;
  readonly codeProduit: string;
  readonly format?: string | null;
  readonly facteur: number;
  readonly prix: number;
}

export interface SubstitutsReceptionDto {
  readonly substituts?: readonly SubstitutDto[] | null;
}

export interface ConstatReceptionDto {
  readonly quantiteLivree: number;
  readonly quantiteRetournee: number;
  readonly quantiteAcceptee: number;
  readonly motifRetourId?: string | null;
  readonly substitution?: SubstitutionReceptionDto | null;
  readonly peremptionLe?: string | null;
  readonly numeroLot?: string | null;
  readonly lieuStockageId?: string | null;
  readonly ecart: string;
  readonly saisie: ActeDto;
}

export interface ArticleReceptionDto {
  readonly denreeId: string;
  readonly denree?: string | null;
  readonly uniteId: string;
  readonly codeProduit: string;
  readonly format?: string | null;
  readonly facteur: number;
  readonly commandee: number;
  readonly commandeeInitiale?: number | null;
  readonly prix: number;
  readonly restante?: number | null;
  readonly constat?: ConstatReceptionDto | null;
  readonly photos?: readonly PhotoConstatDto[] | null;
}

export interface RetourReceptionDto {
  readonly denreeId: string;
  readonly denree?: string | null;
  readonly motifRetourId: string;
  readonly quantite: number;
  readonly prix: number;
  readonly montant: number;
}

export interface RemboursementReceptionDto {
  readonly numero: string;
  readonly montant: number;
  readonly emiseLe: string;
  readonly retours?: readonly RetourReceptionDto[] | null;
}

export interface LigneCommandeeAvisDto {
  readonly codeProduit: string;
  readonly denree?: string | null;
  readonly format?: string | null;
  readonly quantite: number;
}

export interface LigneAnnonceeAvisDto {
  readonly codeProduit: string;
  readonly quantite: number;
  readonly lot?: string | null;
  readonly peremption?: string | null;
}

export interface EcartAvisDto {
  readonly type: string;
  readonly commandee?: LigneCommandeeAvisDto | null;
  readonly annoncee?: LigneAnnonceeAvisDto | null;
  readonly difference?: number | null;
}

export interface AvisLivraisonReceptionDto {
  readonly id: string;
  readonly numero: string;
  readonly recuLe: string;
  readonly livraisonPrevue?: string | null;
  readonly conforme: boolean;
  readonly ecarts?: readonly EcartAvisDto[] | null;
}

export interface ReceptionDetailDto {
  readonly commande: CommandeDto;
  readonly etat: string;
  readonly rang?: number | null;
  readonly reliquat?: string | null;
  readonly soldeReliquat?: SoldeReliquatDto | null;
  readonly livraisonsPrecedentes?: readonly LivraisonPrecedenteDto[] | null;
  readonly version: number;
  readonly numeroBonLivraison?: string | null;
  readonly livreeLe?: string | null;
  readonly commencee?: ActeDto | null;
  readonly attestee?: ActeDto | null;
  readonly articles?: readonly ArticleReceptionDto[] | null;
  readonly montantRetours: number;
  readonly remboursement?: RemboursementReceptionDto | null;
  readonly avisLivraison?: AvisLivraisonReceptionDto | null;
}
