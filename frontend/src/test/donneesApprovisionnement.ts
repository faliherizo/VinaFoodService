import type { Commande, LigneCommande, Site } from "../approvisionnement/domaine/modele/Commande";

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
  commentaire: null, envoyeeLe: null, lignesCommandees: [LAIT, POULET] };

export const A_VALIDER: Commande = { ...BROUILLON, etat: "A_VALIDER", version: 1,
  soumission: { par: "Alex Morin", le: "2026-12-05T15:00:00Z" } };

export const ENVOYEE: Commande = { ...A_VALIDER, id: "c-2", numero: "C-2026-0002", etat: "ENVOYEE", version: 2,
  decision: { par: "Sam Tremblay", le: "2026-12-05T16:00:00Z" }, envoyeeLe: "2026-12-05T16:00:00Z" };
