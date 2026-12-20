/** Réponses de l'API des échanges fournisseurs (`/api/v1/integration`), telles que reçues. */
export interface ConnecteurDto {
  readonly fournisseur: string;
  readonly fournisseurCode: string;
  readonly fournisseurNom: string;
  readonly reglage: { readonly protocole: string; readonly adresse?: string | null; readonly secret?: string | null;
    readonly capacites: readonly ("PRIX" | "BONS" | "AVIS")[]; readonly frequenceHeures: number; readonly actif: boolean };
  readonly sante: { readonly dernierSucces?: string | null; readonly dernierEchec?: string | null; readonly dernierCode?: string | null;
    readonly echecsConsecutifs: number; readonly ouvertJusqua?: string | null; readonly prochainTirage?: string | null;
    readonly quarantaine: number };
  readonly version: number;
}

export interface EchangeDto {
  readonly id: string;
  readonly fournisseur: string;
  readonly type: "PRIX" | "BON" | "AVIS" | "TEST";
  readonly resultat: "SUCCES" | "ECHEC" | "REFUSE";
  readonly le: string;
  readonly dureeMillisecondes: number;
  readonly volume: number;
  readonly quarantaine: number;
  readonly code?: string | null;
  readonly reference?: string | null;
}

export interface EnvoiBonDto {
  readonly id: string;
  readonly fournisseur: string;
  readonly commande: string;
  readonly numeroCommande: string;
  readonly suivi: { readonly etat: "EN_ATTENTE" | "ENVOYE" | "ABANDONNE"; readonly essais: number; readonly prochainEssai?: string | null;
    readonly dernierCode?: string | null; readonly programmeLe: string; readonly envoyeLe?: string | null };
}

export interface AvisLivraisonDto {
  readonly id: string;
  readonly numero: string;
  readonly fournisseur: string;
  readonly commande: { readonly id: string; readonly numero: string; readonly site: string };
  readonly recuLe: string;
  readonly lignes: number;
}

export interface AvisDetailDto {
  readonly avis: AvisLivraisonDto;
  readonly livraisonPrevue?: string | null;
  readonly conforme: boolean;
  readonly ecarts: readonly {
    readonly type: "CONFORME" | "QUANTITE" | "MANQUANT" | "SUBSTITUTION" | "NON_COMMANDE";
    readonly commandee?: { readonly codeProduit: string; readonly denree: string; readonly format: string; readonly quantite: number } | null;
    readonly annoncee?: { readonly codeProduit: string; readonly quantite: number } | null;
    readonly difference?: number | null;
  }[];
}

export interface ResultatEchangeDto {
  readonly type: "PRIX" | "BON" | "AVIS" | "TEST";
  readonly resultat: "SUCCES" | "ECHEC" | "REFUSE";
  readonly code?: string | null;
  readonly liste?: { readonly liste: string; readonly etat: string; readonly lignes: number; readonly enQuarantaine: number;
    readonly enErreur: number } | null;
  readonly absentes?: readonly string[] | null;
}
