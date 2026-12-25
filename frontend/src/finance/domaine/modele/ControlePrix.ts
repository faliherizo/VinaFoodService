import type { Conversion } from "./Budgets";

/** Portée de l'utilisateur sur le contrôle des prix facturés : tout le tenant, son fournisseur (lecture seule) ou ses sites. */
export type PerimetreControle = "TENANT" | "FOURNISSEUR" | "SITES";

/** Résultat du contrôle d'une ligne de facture contre le prix convenu et la quantité reçue (EF-43). */
export type StatutLigneControlee = "CONFORME" | "SOUS_LE_SEUIL" | "EN_ECART" | "SUSPENDU" | "SANS_PRIX";

/** Suite d'un écart : crédit (surfacturation, quantité facturée au-delà de la reçue) ou charge (sous-facturation). */
export type NatureDemande = "CREDIT" | "CHARGE";

/** Cycle de vie d'une demande de crédit ou de charge au fournisseur. */
export type EtatDemande = "BROUILLON" | "EMISE" | "ACCEPTEE" | "REFUSEE" | "REGLEE";

/** Provenance du prix de référence : prix convenu au contrat, sinon prix de la liste en vigueur. */
export type SourcePrix = "CONTRAT" | "LISTE_PRIX";

export const ETATS_DEMANDE: readonly EtatDemande[] = ["BROUILLON", "EMISE", "ACCEPTEE", "REFUSEE", "REGLEE"];

export interface FournisseurControle {
  readonly id: string;
  readonly nom: string;
}

export interface SiteControle {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

/** Tolérances du tenant et seuil au-delà duquel une autre personne émet la demande. */
export interface TolerancesControle {
  readonly tolerancePourcentage: number;
  readonly toleranceMontant: number;
  /** `null` : aucun double contrôle. */
  readonly seuilDoubleControle: number | null;
  readonly version: number;
}

/** Qui répond aux demandes émises (VF-46, ADR 0174) : l'acheteur qui consigne, le fournisseur dans le portail, ou l'un et l'autre. */
export const REPONSES_DEMANDES = ["LES_DEUX", "ACHETEUR", "FOURNISSEUR"] as const;
export type ReponseDemandes = (typeof REPONSES_DEMANDES)[number];

/** Canal d'une réponse, déterminé par le serveur : consignée par l'acheteur, ou donnée par le fournisseur dans le portail. */
export type CanalReponse = "CONSIGNEE" | "PORTAIL_FOURNISSEUR";

export interface ParametresControle extends TolerancesControle {
  readonly reponseDemandes: ReponseDemandes;
}

export interface ReferencesControle {
  readonly perimetre: PerimetreControle;
  readonly fournisseurs: readonly FournisseurControle[];
  readonly sites: readonly SiteControle[];
  /** Semaine ISO du jour, `AAAA-Www`. */
  readonly semaineCourante: string;
  readonly parametres: TolerancesControle & { readonly devise: string };
}

/** Demande qui porte déjà la ligne (non refusée). */
export interface DemandeDeLigne {
  readonly id: string;
  readonly numero: string;
  readonly nature: NatureDemande;
  readonly etat: EtatDemande;
}

export interface LigneControlee {
  readonly factureId: string;
  readonly factureNumero: string;
  readonly fournisseurId: string;
  readonly fournisseurNom: string;
  readonly siteId: string;
  readonly siteNom: string;
  readonly dateFacture: string;
  readonly commandeNumero: string;
  readonly devise: string;
  readonly receptionAttestee: boolean;
  readonly livreeLe: string | null;
  readonly denreeId: string;
  readonly designation: string;
  readonly quantiteFacturee: number;
  readonly prixFacture: number;
  readonly quantiteRecue: number | null;
  readonly prixConvenu: number | null;
  readonly sourcePrix: SourcePrix | null;
  readonly tolerancePourcentage: number;
  readonly toleranceMontant: number;
  readonly ecartPrix: number;
  readonly ecartQuantite: number;
  readonly ecart: number;
  readonly statut: StatutLigneControlee;
  readonly suite: NatureDemande | null;
  readonly demande: DemandeDeLigne | null;
  /** Facture étrangère (VF-44) : prix publiés dans la devise de tenue, devise, montant et prix d'origine, taux appliqué. */
  readonly conversion: Conversion | null;
  readonly prixOrigine: number | null;
}

export interface IndicateursControle {
  readonly facturesControlees: number;
  readonly lignesEnEcart: number;
  readonly montantEnEcart: number;
}

export interface PageControle<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export interface ControleHebdomadaire {
  readonly semaine: string;
  readonly du: string;
  readonly au: string;
  readonly indicateurs: IndicateursControle;
  readonly lignes: PageControle<LigneControlee>;
}

export interface FiltresControle {
  readonly semaine: string;
  /** Vide : tous les fournisseurs de la portée. */
  readonly fournisseurId: string;
  readonly ecartsSeulement: boolean;
}

/** Article d'une commande envoyée, tel que proposé à la saisie d'une facture. */
export interface ArticleCommande {
  readonly denreeId: string;
  readonly designation: string;
  readonly codeProduit: string;
  readonly format: string;
  readonly quantiteCommandee: number;
  readonly quantiteRecue: number | null;
  readonly prixCommande: number;
}

export interface CommandeAFacturer {
  readonly commandeId: string;
  readonly numero: string;
  readonly fournisseurId: string;
  readonly fournisseurNom: string;
  readonly siteId: string;
  readonly siteNom: string;
  readonly receptionAttestee: boolean;
  readonly livreeLe: string | null;
  readonly articles: readonly ArticleCommande[];
}

/** Ligne saisie d'une facture : quantité et prix tels que tapés (le serveur les contrôle). */
export interface LigneFactureSaisie {
  readonly denreeId: string;
  readonly quantiteFacturee: string;
  readonly prixFacture: string;
}

export interface SaisieFacture {
  readonly numero: string;
  readonly dateFacture: string;
  readonly commandeNumero: string;
  readonly devise: string;
  readonly lignes: readonly LigneFactureSaisie[];
}

export interface ActeDemande {
  readonly par: string;
  readonly le: string;
}

export interface Demande {
  readonly id: string;
  readonly numero: string;
  readonly nature: NatureDemande;
  readonly etat: EtatDemande;
  readonly fournisseurId: string;
  readonly fournisseurNom: string;
  readonly siteId: string;
  readonly factureId: string;
  readonly factureNumero: string;
  readonly montant: number;
  readonly devise: string;
  readonly preparee: ActeDemande;
  readonly version: number;
}

/** Facteurs figés d'une ligne de demande (ADR 0104). */
export interface FacteursEcart {
  readonly prixConvenu: number | null;
  readonly prixFacture: number;
  readonly quantiteFacturee: number;
  readonly quantiteRecue: number | null;
  readonly sourcePrix: SourcePrix | null;
  readonly ecartPrix: number;
  readonly ecartQuantite: number;
}

export interface LigneDemandee {
  readonly denreeId: string;
  readonly designation: string;
  readonly montant: number;
  readonly facteurs: FacteursEcart;
}

export interface DetailDemande {
  readonly demande: Demande;
  readonly motif: string;
  readonly lignes: readonly LigneDemandee[];
  readonly actes: {
    readonly preparation: ActeDemande;
    readonly emission: ActeDemande | null;
    readonly reponse: (ActeDemande & { readonly acceptee: boolean; readonly motifRefus: string | null; readonly canal: CanalReponse;
      /** Montant accepté d'une acceptation partielle ; `null` pour une acceptation totale ou un refus (ADR 0209). */
      readonly montantAccepte: number | null }) | null;
    readonly reglement: ActeDemande | null;
  };
}

export interface SaisieDemande {
  readonly factureId: string;
  readonly denreeIds: readonly string[];
  readonly motif: string;
}

export interface DemandeCreee {
  readonly id: string;
  readonly numero: string;
  readonly nature: NatureDemande;
  readonly montant: number;
}

/** Réponse du fournisseur consignée par la conseillère ; un refus porte son motif, une acceptation partielle son montant accepté. */
export interface ReponseFournisseur {
  readonly acceptee: boolean;
  readonly motif: string;
  /** Montant accepté tel que tapé ; vide ou absent : acceptation totale. */
  readonly montantAccepte?: string;
}

/** Paramètres saisis, tels que tapés ; un seuil vide : aucun double contrôle. */
export interface SaisieParametresControle {
  readonly tolerancePourcentage: string;
  readonly toleranceMontant: string;
  readonly seuilDoubleControle: string;
  readonly reponseDemandes: ReponseDemandes;
}

/** Pièce jointe d'une demande (VF-41) : bon de livraison, photo, courriel ; PDF, JPEG ou PNG, au plus cinq par demande. */
export interface PieceJointe {
  readonly id: string;
  readonly nom: string;
  readonly typeMedia: string;
  readonly taille: number;
  readonly empreinte: string;
  readonly deposeePar: string;
  readonly deposeeLe: string;
}
