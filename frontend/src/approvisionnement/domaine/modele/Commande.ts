/** États d'une commande (VF-09, ADR 0122) ; un état inconnu du client est montré tel quel, jamais modifiable. */
export const ETATS_COMMANDE = ["BROUILLON", "A_VALIDER", "ENVOYEE"] as const;
export type EtatCommande = (typeof ETATS_COMMANDE)[number] | "INCONNU";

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
  readonly etat: string;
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
