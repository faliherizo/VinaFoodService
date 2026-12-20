import type {
  Budget, CompteAPayer, EtatImputation, ImputationEnReprise, Consommation, DetailBudget, Ecriture, FiltreEcritures, FiltreListeBudgets, FiltresBudgets, PageBudgets, Previsionnel,
  ParametresDevise, ReferencesBudgets, SaisieBudget, SaisieDebours, SaisieParametresBudget, SaisieTauxChange, TauxChange,
} from "../../domaine/modele/Budgets";

/**
 * Budgets par site et prestataire, consommation (budget, réalisé, engagé, à payer), prévisionnel hebdomadaire, journal des écritures
 * et débours (VF-22, EF-51 à EF-53). Hors portée ou autre tenant : 404 ; version dépassée : 409.
 */
export interface BudgetsGateway {
  lireReferences(): Promise<ReferencesBudgets>;
  lireConsommation(filtres: FiltresBudgets): Promise<Consommation>;
  /** Six semaines finissant à `semaine` ; `siteId` vide : tous les sites de la portée. */
  lirePrevisionnel(semaine: string, siteId: string): Promise<Previsionnel>;
  saisirPrevisionnel(siteId: string, semaine: string, montant: string): Promise<void>;
  listerBudgets(filtre: FiltreListeBudgets, page: number): Promise<PageBudgets<Budget>>;
  lireBudget(id: string): Promise<DetailBudget>;
  creerBudget(saisie: SaisieBudget): Promise<{ readonly id: string }>;
  reviserBudget(id: string, montants: readonly string[], version: number): Promise<void>;
  approuverBudget(id: string, version: number): Promise<void>;
  listerEcritures(filtre: FiltreEcritures, page: number): Promise<PageBudgets<Ecriture>>;
  listerComptesAPayer(exercice: number, siteId: string, page: number): Promise<PageBudgets<CompteAPayer>>;
  saisirDebours(factureId: string, saisie: SaisieDebours): Promise<{ readonly id: string }>;
  remplacerParametres(saisie: SaisieParametresBudget, version: number): Promise<void>;
  /** File de reprise des imputations (VF-41) ; `etat` vide : tous les états. */
  listerImputations(etat: EtatImputation | "", page: number): Promise<PageBudgets<ImputationEnReprise>>;
  /** Remet en attente une imputation abandonnée ; une autre : 409 `finance.imputation.non-relancable`. */
  relancerImputation(id: string): Promise<void>;
  /** Devise de tenue et version des paramètres financiers (VF-44, ADR 0172). */
  lireDevises(): Promise<ParametresDevise>;
  /** Figée dès le premier budget ou la première écriture : 400 `finance.devise.tenue-figee`. */
  remplacerDeviseTenue(devise: string, parametres: ParametresDevise): Promise<void>;
  /** Taux de change du tenant, le plus récent d'abord ; `devise` vide : toutes. */
  listerTauxChange(devise: string, page: number): Promise<PageBudgets<TauxChange>>;
  ajouterTauxChange(saisie: SaisieTauxChange): Promise<{ readonly id: string }>;
}
