import type { CommandeAFacturer, Demande, DetailDemande, LigneControlee, ReferencesControle } from "../finance/domaine/modele/ControlePrix";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "./ConfigurationMemoire";
import type { DonneesControlePrix } from "./ControlePrixMemoire";

/** Données fictives du contrôle des prix facturés (VF-21). */
export const REFERENCES_CONTROLE: ReferencesControle = {
  perimetre: "TENANT",
  fournisseurs: [{ id: "boreal", nom: "Distribution Boréal" }, { id: "nordique", nom: "Boucherie Nordique" }],
  sites: [{ id: "camp", code: "CAMP", nom: "Camp nord" }],
  semaineCourante: "2026-W48",
  parametres: { tolerancePourcentage: 1, toleranceMontant: 5, seuilDoubleControle: 1000, devise: "CAD", version: 1 },
};

export const LIGNE_EN_ECART: LigneControlee = { factureId: "f1", factureNumero: "F-77812", fournisseurId: "boreal", fournisseurNom: "Distribution Boréal",
  siteId: "camp", siteNom: "Camp nord", dateFacture: "2026-11-24", commandeNumero: "C-2026-0003", devise: "CAD", receptionAttestee: true,
  livreeLe: "2026-11-24", denreeId: "saumon", designation: "Saumon frais", quantiteFacturee: 40, prixFacture: 21, quantiteRecue: 40, prixConvenu: 19.8,
  sourcePrix: "CONTRAT", tolerancePourcentage: 1, toleranceMontant: 5, ecartPrix: 48, ecartQuantite: 0, ecart: 48, statut: "EN_ECART",
  suite: "CREDIT", demande: null, conversion: null, prixOrigine: null };

export const LIGNE_DEMANDEE: LigneControlee = { ...LIGNE_EN_ECART, denreeId: "beurre", designation: "Beurre non salé", prixConvenu: 9.5, prixFacture: 9.95,
  quantiteFacturee: 60, quantiteRecue: 60, ecartPrix: 27, ecart: 27, demande: { id: "d1", numero: "CR-2026-0001", nature: "CREDIT", etat: "EMISE" } };

export const LIGNE_SOUS_SEUIL: LigneControlee = { ...LIGNE_EN_ECART, factureId: "f2", factureNumero: "F-77841", fournisseurId: "nordique",
  fournisseurNom: "Boucherie Nordique", denreeId: "laitue", designation: "Laitue romaine", prixConvenu: 2.1, prixFacture: 1.95, quantiteFacturee: 30,
  quantiteRecue: 30, sourcePrix: "LISTE_PRIX", ecartPrix: -4.5, ecart: -4.5, statut: "SOUS_LE_SEUIL", suite: null };

export const LIGNE_QUANTITE: LigneControlee = { ...LIGNE_EN_ECART, factureId: "f3", factureNumero: "F-77856", denreeId: "farine", designation: "Farine tout usage",
  prixConvenu: 1.18, prixFacture: 1.18, quantiteFacturee: 40, quantiteRecue: 20, ecartPrix: 0, ecartQuantite: 23.6, ecart: 23.6 };

export const LIGNE_CHARGE: LigneControlee = { ...LIGNE_EN_ECART, factureId: "f4", factureNumero: "F-77870", denreeId: "oeufs", designation: "Œufs",
  prixConvenu: 4, prixFacture: 3, quantiteFacturee: 30, quantiteRecue: 30, ecartPrix: -30, ecart: -30, suite: "CHARGE" };

export const LIGNE_SUSPENDUE: LigneControlee = { ...LIGNE_EN_ECART, factureId: "f5", factureNumero: "F-77890", denreeId: "riz", designation: "Riz",
  receptionAttestee: false, livreeLe: null, quantiteRecue: null, prixConvenu: null, sourcePrix: null, ecartPrix: 0, ecart: 0, statut: "SUSPENDU", suite: null };

export const LIGNE_CONFORME: LigneControlee = { ...LIGNE_SOUS_SEUIL, denreeId: "pain", designation: "Pain", ecartPrix: 0, ecart: 0, statut: "CONFORME" };

export const DEMANDE_EMISE: Demande = { id: "d1", numero: "CR-2026-0001", nature: "CREDIT", etat: "EMISE", fournisseurId: "boreal",
  fournisseurNom: "Distribution Boréal", siteId: "camp", factureId: "f1", factureNumero: "F-77812", montant: 27, devise: "CAD",
  preparee: { par: "conseillere", le: "2026-11-26T14:00:00Z" }, version: 1 };

export const DEMANDE_BROUILLON: Demande = { ...DEMANDE_EMISE, id: "d2", numero: "CH-2026-0001", nature: "CHARGE", etat: "BROUILLON", montant: 30,
  factureNumero: "F-77870", version: 0 };

export const DEMANDE_ACCEPTEE: Demande = { ...DEMANDE_EMISE, id: "d3", numero: "CR-2026-0002", etat: "ACCEPTEE", version: 2 };

export const DETAIL_EMISE: DetailDemande = { demande: DEMANDE_EMISE, motif: "Prix facturé au-dessus du prix convenu", lignes: [{ denreeId: "beurre",
  designation: "Beurre non salé", montant: 27, facteurs: { prixConvenu: 9.5, prixFacture: 9.95, quantiteFacturee: 60, quantiteRecue: 60,
    sourcePrix: "CONTRAT", ecartPrix: 27, ecartQuantite: 0 } }],
actes: { preparation: { par: "conseillere", le: "2026-11-26T14:00:00Z" }, emission: { par: "conseiller-b", le: "2026-11-26T15:00:00Z" },
  reponse: null, reglement: null } };

export const DETAIL_BROUILLON: DetailDemande = { ...DETAIL_EMISE, demande: DEMANDE_BROUILLON, lignes: [{ denreeId: "oeufs", designation: "Œufs", montant: 30,
  facteurs: { prixConvenu: null, prixFacture: 3, quantiteFacturee: 30, quantiteRecue: null, sourcePrix: null, ecartPrix: -30, ecartQuantite: 0 } }],
actes: { ...DETAIL_EMISE.actes, emission: null } };

export const DETAIL_ACCEPTEE: DetailDemande = { ...DETAIL_EMISE, demande: DEMANDE_ACCEPTEE,
  actes: { ...DETAIL_EMISE.actes, reponse: { par: "conseillere", le: "2026-11-27T10:00:00Z", acceptee: true, motifRefus: null, canal: "CONSIGNEE",
    montantAccepte: null } } };

export const DETAIL_ACCEPTEE_EN_PARTIE: DetailDemande = { ...DETAIL_ACCEPTEE,
  actes: { ...DETAIL_ACCEPTEE.actes, reponse: { par: "conseillere", le: "2026-11-27T10:00:00Z", acceptee: true, motifRefus: null, canal: "CONSIGNEE",
    montantAccepte: 20 } } };

export const DETAIL_REFUSEE: DetailDemande = { ...DETAIL_EMISE, demande: { ...DEMANDE_EMISE, id: "d4", numero: "CR-2026-0003", etat: "REFUSEE" },
  actes: { ...DETAIL_EMISE.actes, reponse: { par: "fournisseur-boreal", le: "2026-11-27T10:00:00Z", acceptee: false, motifRefus: "Prix révisé au contrat",
    canal: "PORTAIL_FOURNISSEUR", montantAccepte: null } } };

export const COMMANDE: CommandeAFacturer = { commandeId: "c3", numero: "C-2026-0003", fournisseurId: "boreal", fournisseurNom: "Distribution Boréal",
  siteId: "camp", siteNom: "Camp nord", receptionAttestee: true, livreeLe: "2026-11-24", articles: [
    { denreeId: "poulet", designation: "Poitrine de poulet", codeProduit: "DN-44120", format: "Caisse de 18 kg", quantiteCommandee: 3, quantiteRecue: 2,
      prixCommande: 88 },
    { denreeId: "lait", designation: "Lait 2 %", codeProduit: "DN-20410", format: "Caisse de 16 l", quantiteCommandee: 1, quantiteRecue: null,
      prixCommande: 21.4 }] };

export function contenuControlePrix(): DonneesControlePrix {
  return { references: REFERENCES_CONTROLE, lignes: [LIGNE_EN_ECART, LIGNE_DEMANDEE, LIGNE_SOUS_SEUIL, LIGNE_QUANTITE, LIGNE_CHARGE, LIGNE_SUSPENDUE,
    LIGNE_CONFORME], demandes: [DEMANDE_EMISE, DEMANDE_BROUILLON, DEMANDE_ACCEPTEE],
  details: [DETAIL_EMISE, DETAIL_BROUILLON, DETAIL_ACCEPTEE, DETAIL_REFUSEE], commandes: [COMMANDE] };
}

/** Configuration dont l'utilisateur détient ces permissions du module finance (en plus des autres). */
export function permissionsControle(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS.filter((permission) => !permission.startsWith("finance.")), ...permissions];
  return configuration;
}
