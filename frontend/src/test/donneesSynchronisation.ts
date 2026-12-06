import type { OperationLocale, PaquetSite } from "../synchronisation/domaine/modele/Synchronisation";

/** Données fictives d'un site téléchargé (VF-15) : une réception attendue, deux motifs de retour, une prise d'inventaire. */
export const PAQUET: PaquetSite = {
  site: { id: "site-nord", nom: "Camp Nord" },
  validite: { telechargeLe: "2026-12-05T11:00:00Z", valideJusquau: "2026-12-08T11:00:00Z", dureeHeures: 72 },
  receptions: [{ commandeId: "cmd-1", numero: "BC-2026-0042", numeroBonLivraison: "BL-881", livreeLe: "2026-12-05", version: 3,
    articles: [{ denreeId: "farine", denreeNom: "Farine tout usage", format: "sac 20 kg", commandee: 4, livree: null },
      { denreeId: "lait", denreeNom: "Lait 2 %", format: "caisse 4 × 4 L", commandee: 6, livree: 6 }] }],
  motifsRetour: [{ id: "motif-bris", code: "BRIS", libelles: { "fr-CA": "Emballage brisé", "en-CA": "Broken packaging" } },
    { id: "motif-temp", code: "TEMP", libelles: { "fr-CA": "Température non conforme" } }],
  prise: { id: "prise-1", commenceeLe: "2026-12-05T10:30:00Z", lignes: [
    { denreeId: "farine", denreeNom: "Farine tout usage", uniteId: "kg", quantite: null, compteeLe: null },
    { denreeId: "lait", denreeNom: "Lait 2 %", uniteId: "l", quantite: 12, compteeLe: "2026-12-05T10:40:00Z" }] },
};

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
