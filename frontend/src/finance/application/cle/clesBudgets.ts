import type { FiltreEcritures, FiltreListeBudgets, FiltresBudgets } from "../../domaine/modele/Budgets";

/** Clés de cache des budgets, préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesBudgets = {
  tout: (locataire: string) => ["budgets", locataire] as const,
  references: (locataire: string) => ["budgets", locataire, "references"] as const,
  consommation: (locataire: string, filtres: FiltresBudgets) =>
    ["budgets", locataire, "consommation", filtres.exercice, filtres.siteId, filtres.prestataireId, filtres.frequence] as const,
  previsionnel: (locataire: string, semaine: string, siteId: string) => ["budgets", locataire, "previsionnel", semaine, siteId] as const,
  liste: (locataire: string, filtre: FiltreListeBudgets, page: number) =>
    ["budgets", locataire, "liste", filtre.exercice, filtre.siteId, filtre.etat, page] as const,
  budget: (locataire: string, id: string) => ["budgets", locataire, "budget", id] as const,
  ecritures: (locataire: string, filtre: FiltreEcritures, page: number) =>
    ["budgets", locataire, "ecritures", filtre.exercice, filtre.siteId, filtre.nature, page] as const,
  comptes: (locataire: string, exercice: number, siteId: string, page: number) => ["budgets", locataire, "comptes", exercice, siteId, page] as const,
  imputations: (locataire: string, etat: string, page: number) => ["budgets", locataire, "imputations", etat, page] as const,
  devises: (locataire: string) => ["budgets", locataire, "devises"] as const,
  tauxChange: (locataire: string, devise: string, page: number) => ["budgets", locataire, "taux-change", devise, page] as const,
};
