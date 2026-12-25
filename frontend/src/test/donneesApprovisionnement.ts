import type { Commande, LigneCommande, Site } from "../approvisionnement/domaine/modele/Commande";
import type { ArticleReception, AvisReception, MotifRetour, Reception } from "../approvisionnement/domaine/modele/Reception";

/** Données fictives des écrans de commandes (VF-09). */
export const NORD: Site = { id: "s-nord", code: "CAMP-NORD", nom: "Camp Nord" };
export const LAC: Site = { id: "s-lac", code: "CAMP-LAC", nom: "Camp du Lac" };

export const POULET: LigneCommande = { denreeId: "d-poulet", denree: "Poitrine de poulet", uniteId: "u-kg", codeProduit: "N-118",
  format: "caisses de 18 kg", facteur: 18, besoinMenus: 9, stock: 0, enAttente: 0, net: 9, proposee: 1, quantite: 1, prix: 89.5,
  montant: 89.5 };
export const LAIT: LigneCommande = { denreeId: "d-lait", denree: "Lait 2 %", uniteId: "u-l", codeProduit: "N-204",
  format: "caisses de 16 L", facteur: 16, besoinMenus: 12, stock: 0, enAttente: 4, net: 8, proposee: 1, quantite: 1, prix: 21.4,
  montant: 21.4 };

export const BROUILLON: Commande = { id: "c-1", numero: "C-2026-0001", siteId: "s-nord", site: "Camp Nord", fournisseurId: "f-nord",
  fournisseur: "Distribution Nord", livraisonLe: "2026-12-07", etat: "BROUILLON", montant: 110.9, lignes: 2, du: "2026-12-07",
  au: "2026-12-13", version: 0, preparation: { par: "Alex Morin", le: "2026-12-05T14:00:00Z" }, soumission: null, decision: null,
  commentaire: null, envoyeeLe: null, lignesCommandees: [LAIT, POULET], statut: "BROUILLON", avenant: 0, confirmation: null,
  annulation: null, echecsEnvoi: [], avenants: [] };

export const A_VALIDER: Commande = { ...BROUILLON, etat: "A_VALIDER", statut: "A_VALIDER", version: 1,
  soumission: { par: "Alex Morin", le: "2026-12-05T15:00:00Z" } };

export const ENVOYEE: Commande = { ...A_VALIDER, id: "c-2", numero: "C-2026-0002", etat: "ENVOYEE", statut: "ENVOYEE", version: 2,
  decision: { par: "Sam Tremblay", le: "2026-12-05T16:00:00Z" }, envoyeeLe: "2026-12-05T16:00:00Z" };

/** Données fictives des écrans de réception (VF-10). */
export const MOTIF_QUALITE: MotifRetour = { id: "m-qualite", code: "MAUVAISE_QUALITE",
  libelles: { "fr-CA": "Mauvaise qualité", "en-CA": "Poor quality" }, estEnVigueur: true };
export const MOTIF_RETIRE: MotifRetour = { id: "m-retire", code: "ANCIEN", libelles: { "fr-CA": "Ancien motif" }, estEnVigueur: false };

export const ARTICLE_POULET: ArticleReception = { denreeId: "d-poulet", denree: "Poitrine de poulet", uniteId: "u-kg", codeProduit: "N-118",
  format: "caisses de 18 kg", facteur: 18, commandee: 1, commandeeInitiale: 1, prix: 89.5, restante: null, constat: null, photos: [] };
export const ARTICLE_LAIT: ArticleReception = { denreeId: "d-lait", denree: "Lait 2 %", uniteId: "u-l", codeProduit: "N-204",
  format: "caisses de 16 L", facteur: 16, commandee: 1, commandeeInitiale: 1, prix: 21.4, restante: null, constat: null,
  photos: [] };

export const A_RECEVOIR: Reception = { commande: { ...ENVOYEE, etat: "ENVOYEE" }, etat: "A_RECEVOIR", version: 0, rang: 1,
  reliquat: "AUCUN", soldeReliquat: null, livraisonsPrecedentes: [],
  numeroBonLivraison: null, livreeLe: null, commencee: null, attestee: null, articles: [ARTICLE_LAIT, ARTICLE_POULET], montantRetours: 0,
  remboursement: null, avis: null };

/** Avis du fournisseur (VF-53) : lait en quantité moindre avec lot et péremption, poulet manquant, fromage non commandé. */
export const AVIS_NORD: AvisReception = { numero: "ASN-2026-0412", recuLe: "2026-12-06T21:00:00Z", livraisonPrevue: "2026-12-07",
  estConforme: false, constats: [
    { type: "QUANTITE", commandee: { codeProduit: "N-204", denree: "Lait 2 %", quantite: 1 },
      annoncee: { codeProduit: "N-204", quantite: 0.5, lot: "L-2611", peremptionLe: "2027-01-15" } },
    { type: "NON_COMMANDE", commandee: null, annoncee: { codeProduit: "N-990", quantite: 2, lot: null, peremptionLe: null } },
    { type: "MANQUANT", commandee: { codeProduit: "N-118", denree: "Poitrine de poulet", quantite: 1 }, annoncee: null }] };

export const EN_COURS: Reception = { ...A_RECEVOIR, etat: "EN_COURS", numeroBonLivraison: "BL-88412", livreeLe: "2026-12-07",
  commencee: { par: "Alex Morin", le: "2026-12-07T13:00:00Z" } };
