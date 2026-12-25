/** États enregistrés d'une commande (VF-09, VF-92 ; ADR 0122, 0206) ; un état inconnu du client n'est jamais modifiable. */
export const ETATS_COMMANDE = ["BROUILLON", "A_VALIDER", "ENVOYEE", "CONFIRMEE", "ANNULEE"] as const;
export type EtatCommande = (typeof ETATS_COMMANDE)[number] | "INCONNU";

/**
 * Statut affiché (VF-92, ADR 0206) : dérivé par le serveur de l'état, de la réception attestée et des échecs d'envoi ; c'est lui que
 * montrent la pastille et le filtre de la liste.
 */
export const STATUTS_COMMANDE = [
  "BROUILLON", "A_VALIDER", "ENVOYEE", "CONFIRMEE", "ENVOI_EN_ECHEC", "RECUE_PARTIELLEMENT", "RECUE", "ANNULEE",
] as const;
export type StatutCommande = (typeof STATUTS_COMMANDE)[number] | "INCONNU";

/** Canal d'envoi d'un bon (VF-92) : avis par courriel ou envoi par l'API du fournisseur. */
export type CanalEnvoi = "COURRIEL" | "API" | "INCONNU";

export interface Site {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

export interface Fournisseur {
  readonly id: string;
  readonly nom: string;
}

export interface Unite {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}

export interface PageListe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
}

/** Filtres de la liste ; une valeur vide ne filtre pas. */
export interface FiltresCommandes {
  readonly siteId: string;
  readonly fournisseurId: string;
  /** Statut affiché (VF-92). */
  readonly statut: string;
}

/** Commande listée : noms vides si l'organisation ne les connaît plus. */
export interface CommandeResume {
  readonly id: string;
  readonly numero: string;
  readonly siteId: string;
  readonly site: string;
  readonly fournisseurId: string;
  readonly fournisseur: string;
  readonly livraisonLe: string;
  readonly etat: EtatCommande;
  readonly statut: StatutCommande;
  readonly montant: number;
  readonly lignes: number;
}

/** Acte daté : sujet de la personne et instant ISO. */
export interface Acte {
  readonly par: string;
  readonly le: string;
}

/** Ligne : besoin en unité principale, quantités en unités de commande de l'article. */
export interface LigneCommande {
  readonly denreeId: string;
  readonly denree: string;
  readonly uniteId: string;
  readonly codeProduit: string;
  readonly format: string;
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

/** Confirmation de la réception du bon : consignée par une personne du client (`INTERNE`) ou par le fournisseur (VF-93). */
export interface Confirmation extends Acte {
  readonly origine: "INTERNE" | "FOURNISSEUR";
}

export interface Annulation extends Acte {
  readonly motif: string;
}

/** Échec définitif de l'envoi par un canal, depuis l'instant ISO `le`. */
export interface EchecEnvoi {
  readonly canal: CanalEnvoi;
  readonly le: string;
}

/** Quantité commandée d'une denrée avant et après un avenant (unités de commande). */
export interface ChangementAvenant {
  readonly denreeId: string;
  readonly denree: string;
  readonly avant: number;
  readonly apres: number;
}

export interface Avenant extends Acte {
  readonly numero: number;
  readonly motif: string;
  readonly lignes: readonly ChangementAvenant[];
}

/** Saisie d'un avenant : motif et nouvelles quantités des seules lignes changées. */
export interface SaisieAvenant {
  readonly motif: string;
  readonly lignes: readonly { readonly denreeId: string; readonly quantite: number }[];
}

export interface Commande extends CommandeResume {
  readonly du: string;
  readonly au: string;
  readonly version: number;
  readonly preparation: Acte;
  readonly soumission: Acte | null;
  readonly decision: Acte | null;
  readonly commentaire: string | null;
  readonly envoyeeLe: string | null;
  readonly lignesCommandees: readonly LigneCommande[];
  /** Numéro de l'avenant en vigueur (0 : bon d'origine) et ce qui suit l'envoi (VF-92). */
  readonly avenant: number;
  readonly confirmation: Confirmation | null;
  readonly annulation: Annulation | null;
  readonly echecsEnvoi: readonly EchecEnvoi[];
  /** Historique des avenants, du plus récent au plus ancien. */
  readonly avenants: readonly Avenant[];
}

/** Saisie d'une préparation : dates ISO, vides tant que non saisies (le serveur refuse par champ). */
export interface Preparation {
  readonly siteId: string;
  readonly fournisseurId: string;
  readonly du: string;
  readonly au: string;
  readonly livraisonLe: string;
}

/** Canal d'envoi des bons d'un fournisseur ; courriel vide : portail seulement ; version 0 : jamais réglé. */
export interface Canal {
  readonly courriel: string;
  readonly version: number;
}
