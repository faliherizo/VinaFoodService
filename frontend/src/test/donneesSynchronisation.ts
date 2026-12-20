import type { JourneePaquet, OperationLocale, PaquetSite } from "../synchronisation/domaine/modele/Synchronisation";

/** Données fictives d'un site téléchargé (VF-15) : une réception attendue, deux motifs de retour, une prise d'inventaire. */
export const PAQUET: PaquetSite = {
  site: { id: "site-nord", nom: "Camp Nord" },
  validite: { telechargeLe: "2026-12-05T11:00:00Z", valideJusquau: "2026-12-08T11:00:00Z", dureeHeures: 72 },
  receptions: [{ commandeId: "cmd-1", numero: "BC-2026-0042", numeroBonLivraison: "BL-881", livreeLe: "2026-12-05", version: 3,
    articles: [{ denreeId: "farine", denreeNom: "Farine tout usage", format: "sac 20 kg", commandee: 4, livree: null, annonce: null },
      { denreeId: "lait", denreeNom: "Lait 2 %", format: "caisse 4 × 4 L", commandee: 6, livree: 6, annonce: null }] }],
  motifsRetour: [{ id: "motif-bris", code: "BRIS", libelles: { "fr-CA": "Emballage brisé", "en-CA": "Broken packaging" } },
    { id: "motif-temp", code: "TEMP", libelles: { "fr-CA": "Température non conforme" } }],
  prise: { id: "prise-1", commenceeLe: "2026-12-05T10:30:00Z", lignes: [
    { denreeId: "farine", denreeNom: "Farine tout usage", uniteId: "kg", quantite: null, compteeLe: null },
    { denreeId: "lait", denreeNom: "Lait 2 %", uniteId: "l", quantite: 12, compteeLe: "2026-12-05T10:40:00Z" }] },
  lieux: [], production: null, congelation: null, denreesLot: null,
};

/**
 * Le même site dont le fournisseur a envoyé un avis de livraison (VF-55) : la farine, encore à constater, est annoncée à 3 sacs avec
 * un lot et une péremption, livrés à la place par un autre article ; le lait, déjà constaté, est annoncé conforme.
 */
export const PAQUET_AVIS: PaquetSite = { ...PAQUET, receptions: [{ commandeId: "cmd-1", numero: "BC-2026-0042",
  numeroBonLivraison: "BL-881", livreeLe: "2026-12-05", version: 3, articles: [
    { denreeId: "farine", denreeNom: "Farine tout usage", format: "sac 20 kg", commandee: 4, livree: null, annonce: {
      numeroAvis: "ASN-2026-0412", type: "SUBSTITUTION", quantite: 3, lot: "L-2611", peremptionLe: "2027-01-15", codeSubstitut: "FAR-25" } },
    { denreeId: "lait", denreeNom: "Lait 2 %", format: "caisse 4 × 4 L", commandee: 6, livree: 6, annonce: {
      numeroAvis: "ASN-2026-0412", type: "CONFORME", quantite: 6, lot: "L-LAIT", peremptionLe: null, codeSubstitut: null } }] }] };

/**
 * Le même site avec les registres tenus hors ligne (VF-40) : deux lieux, le dîner du jour (un mets déjà saisi), deux durées, un
 * surplus congelable et un surplus au congélateur, deux denrées à inscrire en lot.
 */
export const JOURNEE_REGISTRES: JourneePaquet = { jour: "2026-12-05", seuilEcartPourcentage: 10,
    typesRepas: [{ id: "diner", code: "DINER", libelles: { "fr-CA": "Dîner", "en-CA": "Lunch" } },
      { id: "souper", code: "SOUPER", libelles: { "fr-CA": "Souper" } }],
    productions: [{ typeRepasId: "diner", recetteId: "pate", nomMets: "Pâté chinois", planifiee: 60, produite: 58, servie: null,
      saisieLe: "2026-12-05T10:50:00Z" },
    { typeRepasId: "diner", recetteId: "soupe", nomMets: "Soupe aux pois", planifiee: 40, produite: null, servie: null,
      saisieLe: "2026-12-05T09:00:00Z" }] };

export const PAQUET_REGISTRES: PaquetSite = {
  ...PAQUET,
  lieux: [{ id: "lieu-froid", nom: "Chambre froide" }, { id: "lieu-cong", nom: "Congélateur 1" }],
  production: JOURNEE_REGISTRES,
  congelation: { durees: [{ id: "p3m", code: "P3M" }, { id: "p14d", code: "P14D" }],
    congelables: [{ surplusId: "surplus-1", nomMets: "Pâté chinois", jour: "2026-12-04", portions: 12 }],
    auCongelateur: [{ congelationId: "cong-1", nom: "Ragoût de boulettes", restantes: 10, utiliserAuPlusTard: "2027-03-01",
      nomLieu: "Congélateur 1" }] },
  denreesLot: [{ denreeId: "farine", nom: "Farine tout usage", uniteId: "kg" }, { denreeId: "lait", nom: "Lait 2 %", uniteId: "l" }],
};

/** Saisie locale d'un registre (VF-40), au statut voulu. */
export function registreLocal(id: string, charge: OperationLocale["charge"], statut: OperationLocale["statut"] = "EN_ATTENTE"):
  OperationLocale {
  return { id, siteId: "site-nord", saisieLe: "2026-12-05T12:10:00Z", designation: "Pâté chinois", statut, code: null,
    conflit: statut === "CONFLIT" ? { auteur: "Marc Tremblay", modifieLe: "2026-12-05T11:50:00Z" } : null, charge };
}

/** Saisie locale d'un compte, au statut voulu. */
export function compteLocal(id: string, statut: OperationLocale["statut"] = "EN_ATTENTE"): OperationLocale {
  return { id, siteId: "site-nord", saisieLe: "2026-12-05T12:00:00Z", designation: "Farine tout usage", statut, code: null,
    conflit: statut === "CONFLIT" ? { auteur: "Marc Tremblay", modifieLe: "2026-12-05T11:30:00Z" } : null,
    charge: { type: "COMPTE_INVENTAIRE", compte: { priseId: "prise-1", denreeId: "farine", quantite: 18, uniteId: "kg",
      estConfirme: false, luLe: "2026-12-05T11:00:00Z" } } };
}

/** Saisie locale d'un constat de réception, au statut voulu. */
export function constatLocal(id: string, statut: OperationLocale["statut"] = "EN_ATTENTE", versionLue = 3): OperationLocale {
  return { id, siteId: "site-nord", saisieLe: "2026-12-05T12:05:00Z", designation: "BC-2026-0042 — Farine tout usage", statut,
    code: statut === "REFUSEE" ? "approvisionnement.reception.attestee" : null,
    conflit: statut === "CONFLIT" ? { auteur: null, modifieLe: "2026-12-05T11:45:00Z" } : null,
    charge: { type: "CONSTAT_RECEPTION", constat: { commandeId: "cmd-1", denreeId: "farine", versionLue, quantiteLivree: 4,
      estConforme: true, motifRetourId: null, quantiteRetournee: null } } };
}
