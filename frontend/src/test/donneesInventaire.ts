import type {
  LignePrise, Mouvement, PositionDenree, Prise, PriseResume, ReferencesInventaire, SyntheseSite, ValeurSite,
} from "../inventaire/domaine/modele/Inventaire";
import type { ContenuInventaire } from "./InventaireMemoire";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "./ConfigurationMemoire";

/** Jeu d'essai de l'inventaire (VF-11) : le camp, trois denrées, quelques mouvements, une prise en cours. */
export const REFERENCES: ReferencesInventaire = {
  motifs: [{ id: "m-bris", code: "BRIS", libelles: { "fr-CA": "Bris", "en-CA": "Breakage" }, estEnVigueur: true },
    { id: "m-don", code: "DON", libelles: { "fr-CA": "Don" }, estEnVigueur: false }],
  periodicites: [{ id: "p-hebdo", code: "HEBDOMADAIRE", libelles: { "fr-CA": "hebdomadaire", "en-CA": "Weekly" }, estEnVigueur: true }],
  unites: [{ id: "u-kg", code: "KG", libelles: { "fr-CA": "kg" }, estEnVigueur: true },
    { id: "u-sac", code: "SAC", libelles: { "fr-CA": "sac de 10 kg" }, estEnVigueur: true }],
};

export const CAMP: ValeurSite = { siteId: "s-camp", code: "CAMP-NORD", nom: "Camp Nord", valeur: 48215.5, nombreDenrees: 3 };

export const SYNTHESE: SyntheseSite = { siteId: "s-camp", valeur: 48215.5, nombreDenrees: 3, nombreNegatifs: 1, nombreHorsSeuil: 1, seuilEcart: 10,
  dernierePrise: { id: "p-1", periodiciteId: "p-hebdo", termineeLe: "2026-11-30T15:00:00Z", ecartValeur: -2.36 }, priseEnCours: null };

export const FARINE: PositionDenree = { denreeId: "d-farine", code: "FAR", nom: "Farine tout usage", unitePrincipaleId: "u-kg", theorique: 3,
  valeur: 3.54, coutUnitaire: 1.18, alerte: "ECART_HORS_SEUIL",
  dernierComptage: { quantite: 5, le: "2026-11-30T15:00:00Z", ecart: -2, ecartPourcentage: -40, estHorsSeuil: true } };
export const SAUMON: PositionDenree = { ...FARINE, denreeId: "d-saumon", code: "SAU", nom: "Saumon frais", theorique: -1, valeur: -19.8,
  coutUnitaire: 19.8, alerte: "STOCK_NEGATIF", dernierComptage: null };
export const BEURRE: PositionDenree = { ...FARINE, denreeId: "d-beurre", code: "BEU", nom: "Beurre non salé", theorique: 10, valeur: 95,
  coutUnitaire: 9.5, alerte: null, dernierComptage: { quantite: 0, le: "2026-11-30T15:00:00Z", ecart: 0, ecartPourcentage: null, estHorsSeuil: false } };

export const MOUVEMENTS: readonly Mouvement[] = [
  { id: "m-1", nature: "AJUSTEMENT", denreeId: "d-farine", nomDenree: "Farine tout usage", quantite: -1.5, uniteId: "u-kg", coutUnitaire: 1.18,
    valeur: -1.77, motifId: "m-bris", commentaire: "Sac percé", origine: null, auteur: "Marc Tremblay", survenuLe: "2026-12-03T13:00:00Z" },
  { id: "m-2", nature: "ENTREE", denreeId: "d-saumon", nomDenree: null, quantite: 4, uniteId: "u-kg", coutUnitaire: 19.8, valeur: 79.2,
    motifId: null, commentaire: null, origine: { type: "RECEPTION", id: "r-1" }, auteur: null, survenuLe: "2026-12-02T13:00:00Z" },
  { id: "m-3", nature: "AUTRE", denreeId: "d-beurre", nomDenree: "Beurre non salé", quantite: 1, uniteId: "u-kg", coutUnitaire: 9.5, valeur: 9.5,
    motifId: null, commentaire: null, origine: { type: "INCONNUE", id: "x" }, auteur: "Julie Gagnon", survenuLe: "2026-12-01T13:00:00Z" },
  { id: "m-4", nature: "PERTE", denreeId: "d-beurre", nomDenree: "Beurre non salé", quantite: -1, uniteId: "u-kg", coutUnitaire: 9.5, valeur: -9.5,
    motifId: null, commentaire: null, origine: null, auteur: "Julie Gagnon", survenuLe: "2026-12-01T12:00:00Z" },
];

export const PRISE_EN_COURS: Prise = { id: "p-2", siteId: "s-camp", periodiciteId: "p-hebdo", etat: "EN_COURS", commenceeLe: "2026-12-04T12:40:00Z",
  commenceePar: "Marc Tremblay", termineeLe: null, comptees: 1, aCompter: 2, aConfirmer: 0, comptageAveugle: true, seuilEcart: 10 };

export const PRISES: readonly PriseResume[] = [
  { id: "p-2", periodiciteId: "p-hebdo", etat: "EN_COURS", commenceeLe: "2026-12-04T12:40:00Z", commenceePar: null, termineeLe: null,
    comptees: 0, aCompter: 2 },
  { id: "p-1", periodiciteId: "p-hebdo", etat: "TERMINEE", commenceeLe: "2026-11-30T12:40:00Z", commenceePar: "Marc Tremblay",
    termineeLe: "2026-11-30T15:00:00Z", comptees: 3, aCompter: 3 },
];

export const LIGNES: readonly LignePrise[] = [
  { denreeId: "d-cheddar", code: "CHE", nom: "Fromage cheddar", unitePrincipaleId: "u-kg", unites: ["u-kg", "u-sac"], quantite: null,
    aConfirmer: false, theorique: null, ecart: null, ecartPourcentage: null },
  { denreeId: "d-beurre", code: "BEU", nom: "Beurre non salé", unitePrincipaleId: "u-kg", unites: ["u-kg"], quantite: 4, aConfirmer: false,
    theorique: null, ecart: null, ecartPourcentage: null },
];

/** Contenu complet de la doublure, surchargé champ par champ. */
export function contenuInventaire(surcharge: ContenuInventaire = {}): ContenuInventaire {
  return { references: REFERENCES, valeurs: [CAMP], synthese: SYNTHESE, positions: [FARINE, SAUMON, BEURRE], mouvements: MOUVEMENTS,
    bilan: [{ denreeId: "d-farine", code: "FAR", nom: "Farine tout usage", unitePrincipaleId: "u-kg", entrees: { quantite: 10, valeur: 11.8 },
      utilisations: { quantite: 5, valeur: 5.9 }, corrections: { quantite: -2, valeur: -2.36 } }],
    prises: PRISES, prise: PRISE_EN_COURS, lignes: LIGNES, ...surcharge };
}

/** Configuration dont l'utilisateur détient ces permissions de l'inventaire, en plus de la navigation complète. */
export function permissionsInventaire(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return configuration;
}
