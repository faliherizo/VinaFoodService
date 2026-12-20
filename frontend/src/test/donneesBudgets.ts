import type {
  Budget, CompteAPayer, Consommation, ConsommationSite, DetailBudget, Ecriture, Previsionnel, ReferencesBudgets, SemainePrevisionnel,
  TauxChange,
} from "../finance/domaine/modele/Budgets";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "./ConfigurationMemoire";
import type { DonneesBudgets } from "./BudgetsMemoire";

/** Données fictives des budgets (VF-22). */
export const REFERENCES_BUDGETS: ReferencesBudgets = {
  exerciceCourant: 2026, aujourdhui: "2026-12-06", semaineCourante: "2026-W49", porteeLimitee: false,
  sites: [{ id: "camp", code: "CAMP", nom: "Camp Lac-Vert", prestataireId: "saveurs", prestataireNom: "Saveurs du Nord" },
    { id: "residence", code: "RES", nom: "Résidence Pointe-Boréale", prestataireId: null, prestataireNom: null }],
  prestataires: [{ id: "saveurs", nom: "Saveurs du Nord" }, { id: "boreale", nom: "Cuisine Boréale" }],
  frequences: ["HEBDOMADAIRE", "MENSUELLE", "ANNUELLE"],
  parametres: { seuilAvertissement: 5, seuilCritique: 10, version: 1 },
  derniereEcriture: "2026-12-02",
  donneesComptables: { connecteurActif: false, dernierChargement: null, dernierEchec: null, enRetard: false },
};

const MONTANTS = { budgetAnnuel: 120000, budgetAuJour: 111000, realise: 108669, engage: 6400, aPayer: 2140, debours: 500, disponible: 4931 };

export const SITE_CAMP: ConsommationSite = { ...MONTANTS, ecartPourcentage: -2.1, statut: "CONFORME", siteId: "camp", siteCode: "CAMP",
  siteNom: "Camp Lac-Vert", prestataireId: "saveurs", prestataireNom: "Saveurs du Nord", budgetId: "b1", etatBudget: "APPROUVE", parts: [],
  nonAttribue: { realise: 0, engage: 0 } };

/** Site desservi par deux prestataires dans l'exercice (ADR 0173) : une part chacun et des écritures hors de leurs périodes. */
export const SITE_DEUX_PRESTATAIRES: ConsommationSite = { ...SITE_CAMP, siteId: "relais", siteCode: "REL", siteNom: "Relais Rivière-Noire",
  prestataireNom: "Cuisine Boréale", prestataireId: "boreale", budgetId: "b3", nonAttribue: { realise: 1250, engage: 0 },
  parts: [{ budgetId: "b4", prestataireId: "saveurs", prestataireNom: "Saveurs du Nord", du: "2026-01-01", au: "2026-06-30", etatBudget: "APPROUVE",
    budgetAnnuel: 60000, budgetAuJour: 60000, realise: 58000, engage: 0, disponible: 2000, ecartPourcentage: -3.3, statut: "CONFORME" },
  { budgetId: "b3", prestataireId: "boreale", prestataireNom: "Cuisine Boréale", du: "2026-07-01", au: "2026-12-31", etatBudget: "APPROUVE",
    budgetAnnuel: 60000, budgetAuJour: 51000, realise: 49419, engage: 6400, disponible: 4181, ecartPourcentage: -3.1, statut: "CONFORME" }] };

export const SITE_RESIDENCE: ConsommationSite = { ...MONTANTS, budgetAnnuel: 0, budgetAuJour: 0, realise: 950, ecartPourcentage: null,
  statut: "SANS_BUDGET", siteId: "residence", siteCode: "RES", siteNom: "Résidence Pointe-Boréale", prestataireId: null, prestataireNom: null,
  budgetId: null, etatBudget: null, parts: [], nonAttribue: { realise: 950, engage: 0 } };

export const CONSOMMATION: Consommation = {
  exercice: 2026, du: "2026-01-01", au: "2026-12-31", aujourdhui: "2026-12-06", partEcoulee: 92.6, devise: "CAD", frequence: "HEBDOMADAIRE",
  seuils: { avertissement: 5, critique: 10 }, indicateurs: { ...MONTANTS, ecartPourcentage: -2.1, statut: "CONFORME" },
  sites: [SITE_CAMP, { ...SITE_CAMP, siteId: "chantier", siteNom: "Chantier Nord", ecartPourcentage: 4.3, statut: "AVERTISSEMENT", prestataireNom: "Cuisine Boréale" },
    { ...SITE_CAMP, siteId: "cafe", siteNom: "Cafétéria Centre-Nord", ecartPourcentage: 0, statut: "CONFORME" }, SITE_RESIDENCE],
  periodes: [{ code: "2026-W48", du: "2026-11-23", au: "2026-11-29", budget: 2300, realise: 2250, engage: 0 }],
};

export const CONSOMMATION_SANS_BUDGET: Consommation = { ...CONSOMMATION, exercice: 2027, partEcoulee: 0,
  indicateurs: { ...MONTANTS, budgetAnnuel: 0, ecartPourcentage: null, statut: "SANS_BUDGET" }, sites: [SITE_RESIDENCE], periodes: [] };

function semaine(numero: number, previsionnel: number, realise: number): SemainePrevisionnel {
  return { semaine: `2026-W${String(numero)}`, du: "2026-11-30", au: "2026-12-06", previsionnel, calcule: previsionnel, saisi: null, source: "CALCULE",
    realise, facteurs: { presences: 1260, repasSansMenu: 0, repasSansPrevision: 1, recettesNonChiffrees: 0, coutsPartiels: 1 } };
}

export const PREVISIONNEL: Previsionnel = { du: "2026-10-26", au: "2026-12-06", siteId: null, estModifiable: false,
  semaines: [semaine(44, 64000, 62000), semaine(45, 66000, 67000), { ...semaine(49, 67000, 0), saisi: 67000, source: "SAISI", calcule: 65000 }] };

export const BUDGET_APPROUVE: Budget = { id: "b1", siteId: "camp", siteNom: "Camp Lac-Vert", prestataireId: "saveurs", prestataireNom: "Saveurs du Nord",
  exercice: 2026, periodeDu: "2026-01-01", periodeAu: "2026-12-31", etat: "APPROUVE", revision: 1, revisionApprouvee: 1, montantAnnuel: 120000, devise: "CAD", version: 1 };

export const BUDGET_BROUILLON: Budget = { ...BUDGET_APPROUVE, id: "b2", etat: "BROUILLON", revision: 2, revisionApprouvee: 1, version: 2,
  siteNom: "Chantier Nord" };

const DOUZE = Array.from({ length: 12 }, () => 10000);

export const DETAIL_APPROUVE: DetailBudget = { budget: BUDGET_APPROUVE, montants: DOUZE, montantsApprouves: null,
  revisions: [{ numero: 1, montantAnnuel: 120000, saisiePar: "conseillere", saisieLe: "2026-01-05T14:00:00Z", approuveePar: "directrice",
    approuveeLe: "2026-01-06T14:00:00Z" }] };

export const DETAIL_BROUILLON: DetailBudget = { budget: BUDGET_BROUILLON, montants: DOUZE.map((montant) => montant + 500), montantsApprouves: DOUZE,
  revisions: [{ numero: 2, montantAnnuel: 126000, saisiePar: "conseillere", saisieLe: "2026-06-05T14:00:00Z", approuveePar: null, approuveeLe: null },
    ...DETAIL_APPROUVE.revisions] };

export const ECRITURE: Ecriture = { id: "e1", siteId: "camp", siteNom: "Camp Lac-Vert", date: "2026-11-30", nature: "COMPTE_A_PAYER", montant: 276,
  devise: "CAD", source: "FACTURE", reference: "F-2026-0001", inscriteLe: "2026-12-01T10:00:00Z",
  conversion: null };

export const COMPTE: CompteAPayer = { factureId: "f1", numero: "F-2026-0001", date: "2026-11-30", fournisseurNom: "Distribution Nord",
  siteId: "camp", siteNom: "Camp Lac-Vert", montant: 276, debourse: 100, solde: 176, devise: "CAD", conversion: null };

/** Facture en devise étrangère convertie au taux en vigueur à sa date (VF-44). */
export const CONVERSION_USD = { devise: "USD", montant: 184, taux: 1.5, dateEffet: "2026-11-28" } as const;

export const TAUX_USD: TauxChange = { id: "t1", devise: "USD", dateEffet: "2026-11-28", taux: 1.5, source: "SAISIE", ajoutePar: "conseillere",
  ajouteLe: "2026-11-28T14:00:00Z" };

export function contenuBudgets(): DonneesBudgets {
  return { references: REFERENCES_BUDGETS, consommation: CONSOMMATION, previsionnel: PREVISIONNEL, budgets: [BUDGET_APPROUVE, BUDGET_BROUILLON],
    details: [DETAIL_APPROUVE, DETAIL_BROUILLON], ecritures: [ECRITURE, { ...ECRITURE, id: "e2", nature: "DEBOURS", montant: -100, reference: "CHQ-1" }],
    comptes: [COMPTE, { ...COMPTE, factureId: "f2", numero: "F-2026-0002", solde: 0, debourse: 276, conversion: CONVERSION_USD }],
    taux: [TAUX_USD, { ...TAUX_USD, id: "t2", devise: "EUR", taux: 1.4625, source: "COMPTABLE" }] };
}

/** Configuration dont l'utilisateur détient ces permissions du module finance (en plus des autres). */
export function permissionsBudgets(...permissions: readonly string[]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS.filter((permission) => !permission.startsWith("finance.")), ...permissions];
  return configuration;
}
