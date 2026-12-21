import type { DetailTransfert, ReferencesFinance, Transfert } from "../finance/domaine/modele/Finance";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "./ConfigurationMemoire";
import type { DonneesFinance } from "./FinanceMemoire";

/** Données fictives des transactions intersites (VF-23). */
export const REFERENCES_FINANCE: ReferencesFinance = {
  typesCharge: [{ id: "type-denrees", code: "TRANSFERT_DENREES", libelles: { "fr-CA": "Transfert de denrées", "en-CA": "Food transfer" }, enVigueur: true },
    { id: "type-retire", code: "RETIRE", libelles: { "fr-CA": "Type retiré" }, enVigueur: false }],
  unites: [{ id: "kg", code: "KG", libelles: { "fr-CA": "kg", "en-CA": "kg" }, enVigueur: true }],
  sites: [{ id: "camp", code: "CAMP", nom: "Camp nord", actif: true, lisible: true, emetteur: true },
    { id: "caf", code: "CAF", nom: "Cafétéria", actif: true, lisible: true, emetteur: true },
    { id: "ferme", code: "FERME", nom: "Site fermé", actif: false, lisible: false, emetteur: false }],
  seuilApprobation: 500,
  cataloguesManquants: [],
};

export const EN_TRANSIT: Transfert = { id: "t1", numero: "T-2026-0001", nature: "DENREES", siteEmetteurId: "camp", siteBeneficiaireId: "caf",
  typeChargeId: "type-denrees", etat: "EN_TRANSIT", valeur: 12.6, chargeInterne: null,
  contenu: { premierObjet: "Farine tout usage", premiereQuantite: 5, premiereUniteId: "kg", nombreLignes: 2 }, envoyeLe: "2026-12-04T14:00:00Z" };

export const A_APPROUVER: Transfert = { ...EN_TRANSIT, id: "t2", numero: "T-2026-0002", nature: "PRODUCTION_CENTRALISEE", etat: "A_APPROUVER",
  valeur: 630, contenu: { premierObjet: "Poulet à la crème", premiereQuantite: 300, premiereUniteId: null, nombreLignes: 1 } };

export const RECU: Transfert = { ...EN_TRANSIT, id: "t3", numero: "T-2026-0003", siteEmetteurId: "caf", siteBeneficiaireId: "camp", etat: "RECU",
  chargeInterne: 7.2, contenu: { ...EN_TRANSIT.contenu, nombreLignes: 1 } };

export const DETAIL_EN_TRANSIT: DetailTransfert = { transfert: EN_TRANSIT, lignes: [
  { rang: 1, objetId: "farine", objetNom: "Farine tout usage", uniteId: "kg", quantite: 5, quantiteRecue: null, coutUnitaire: 1.8, valeur: 9,
    lots: [{ lotId: "lot-farine-1", numero: "F-1042", peremption: "2027-01-15", congeleLe: null, quantite: 5 }] },
  { rang: 2, objetId: "lait", objetNom: "Lait 2 %", uniteId: "kg", quantite: 2, quantiteRecue: null, coutUnitaire: 1.8, valeur: 3.6, lots: [] }],
actes: { envoi: { par: "chef-camp", le: "2026-12-04T14:00:00Z" }, decision: null, motifRefus: null, reception: null, motifEcart: null,
  annulation: null, motifAnnulation: null },
chargeInterne: null, version: 0 };

export const DETAIL_A_APPROUVER: DetailTransfert = { ...DETAIL_EN_TRANSIT, transfert: A_APPROUVER, lignes: [
  { rang: 1, objetId: "poulet-creme", objetNom: "Poulet à la crème", uniteId: null, quantite: 300, quantiteRecue: null, coutUnitaire: 2.1,
    valeur: 630, lots: [] }] };

export function contenuFinance(): DonneesFinance {
  return { references: REFERENCES_FINANCE, transferts: [EN_TRANSIT, A_APPROUVER, RECU], details: [DETAIL_EN_TRANSIT, DETAIL_A_APPROUVER],
    denrees: [{ id: "farine", nom: "Farine tout usage", uniteId: "kg" }, { id: "lait", nom: "Lait 2 %", uniteId: "kg" }],
    mets: [{ id: "saute", nom: "Sauté", uniteId: null }], parametres: { seuilApprobation: 500, version: 1 } };
}

/** Configuration dont l'utilisateur détient ces permissions du module finance (en plus des autres). */
export function permissionsFinance(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS.filter((permission) => !permission.startsWith("finance.")), ...permissions];
  return configuration;
}
