import type { Congelation, Lot, ReferencesCongelation } from "../inventaire/domaine/modele/Inventaire";
import type { Site } from "../production/domaine/modele/Production";
import type { DonneesProduction } from "./ProductionMemoire";

/** Jeu d'essai des lots et du registre de congélation (VF-12) : lots de farine, un congélateur, deux durées, un surplus. */
export const LOT_PROCHE: Lot = { id: "l-1", denreeId: "d-farine", code: "FAR", nom: "Farine tout usage", uniteId: "u-kg", numero: "L-4471",
  quantiteRestante: 6, peremption: "2026-12-05", congeleLe: null, lieu: { id: "c-1", nom: "Congélateur C-1" }, echeance: "PROCHE" };
export const LOT_LOIN: Lot = { ...LOT_PROCHE, id: "l-2", numero: null, quantiteRestante: 10, peremption: "2027-02-15", lieu: null, echeance: null };
export const LOT_PERIME: Lot = { ...LOT_PROCHE, id: "l-3", nom: "", numero: "L-9", peremption: "2026-11-30", echeance: "DEPASSEE" };
export const LOT_CONGELE: Lot = { ...LOT_LOIN, id: "l-4", numero: "L-4471", congeleLe: "2026-12-01", peremption: "2027-03-01" };

export const REFERENCES_CONGELATION: ReferencesCongelation = {
  lieux: [{ id: "c-1", code: "C-1", nom: "Congélateur C-1" }],
  durees: [{ id: "d-3m", code: "P3M", libelles: { "fr-CA": "3 mois", "en-CA": "3 months" }, estEnVigueur: true },
    { id: "d-14j", code: "P14D", libelles: { "fr-CA": "14 jours" }, estEnVigueur: false },
    { id: "d-long", code: "LONGUE", libelles: { "fr-CA": "Longue" }, estEnVigueur: true }],
  surplus: [{ id: "s-pate", nomMets: "Pâté chinois", portions: 12, portionsCongelables: 4, jour: "2026-12-03", utiliserAuPlusTard: "2026-12-05" }],
};

export const PATE_CONGELE: Congelation = { id: "g-1", produit: { type: "SURPLUS", nom: "Pâté chinois", denreeId: null, lotId: null, numeroLot: null,
  surplusId: "s-pate" }, quantite: 8, restante: 5, uniteId: null, congeleLe: "2026-12-03", duree: { id: "d-3m", code: "P3M" },
emplacement: { lieuId: "c-1", nomLieu: "Congélateur C-1", precision: "tablette 3" }, utiliserAuPlusTard: "2027-03-03", echeance: null,
auteur: "Marc Tremblay", enregistreLe: "2026-12-03T14:00:00Z" };
export const BOEUF_CONGELE: Congelation = { ...PATE_CONGELE, id: "g-2", produit: { type: "DENREE", nom: "Bœuf haché", denreeId: "d-boeuf",
  lotId: "l-9", numeroLot: null, surplusId: null }, quantite: 20, restante: 20, uniteId: "u-kg", utiliserAuPlusTard: "2026-12-06",
emplacement: { lieuId: "c-1", nomLieu: "Congélateur C-1", precision: null }, echeance: "PROCHE", auteur: null };
export const SAUCE_SORTIE: Congelation = { ...PATE_CONGELE, id: "g-3", produit: { ...PATE_CONGELE.produit, nom: "Sauce à spaghetti" }, restante: 0,
  echeance: "DEPASSEE" };

const CAMP: Site = { id: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", estActif: true };

/** Production minimale du camp : l'écran des registres lit ses références avant d'ouvrir un onglet. */
export const PRODUCTION_DU_CAMP: DonneesProduction = { sites: [CAMP], references: { typesRepas: [], categoriesPerte: [], causesPerte: [],
  unites: [], lieux: [], cataloguesManquants: [] }, surplus: [], pertes: [] };
