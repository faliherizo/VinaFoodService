import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { BudgetsGateway } from "../finance/application/port/BudgetsGateway";
import type {
  Budget, CompteAPayer, Consommation, EtatImputation, ImputationEnReprise, DetailBudget, Ecriture, FiltreEcritures, FiltreListeBudgets, FiltresBudgets, PageBudgets, Previsionnel,
  ParametresDevise, ReferencesBudgets, SaisieBudget, SaisieDebours, SaisieParametresBudget, SaisieTauxChange, TauxChange,
} from "../finance/domaine/modele/Budgets";

const TAILLE = 20;

/** Données servies par la doublure (fictives). */
export interface DonneesBudgets {
  readonly references?: ReferencesBudgets;
  readonly consommation?: Consommation;
  readonly previsionnel?: Previsionnel;
  readonly budgets?: readonly Budget[];
  readonly details?: readonly DetailBudget[];
  readonly ecritures?: readonly Ecriture[];
  readonly comptes?: readonly CompteAPayer[];
  readonly imputations?: readonly ImputationEnReprise[];
  readonly refusRelance?: Error;
  readonly devises?: ParametresDevise;
  readonly taux?: readonly TauxChange[];
  /** Refus de la devise de tenue (figée par une pièce, par exemple). */
  readonly refusDeviseTenue?: Error;
  /** Ces lectures ou écritures échouent de cette erreur. */
  readonly panneReferences?: Error;
  readonly panneConsommation?: Error;
  readonly pannePrevisionnel?: Error;
  readonly panneListes?: Error;
  readonly panneDevises?: Error;
  readonly refusBudget?: Error;
  readonly refusApprobation?: Error;
  readonly refusDebours?: Error;
  readonly refusPrevisionnel?: Error;
  readonly refusParametres?: Error;
}

export const REFERENCES_BUDGETS_VIDES: ReferencesBudgets = { exerciceCourant: 2026, aujourdhui: "2026-12-06", semaineCourante: "2026-W49",
  porteeLimitee: false, sites: [], prestataires: [], frequences: ["MENSUELLE"], parametres: { seuilAvertissement: 5, seuilCritique: 10, version: 0 },
  derniereEcriture: null, donneesComptables: { connecteurActif: false, dernierChargement: null, dernierEchec: null, enRetard: false } };

const SANS_DONNEES: Consommation = { exercice: 2026, du: "2026-01-01", au: "2026-12-31", aujourdhui: "2026-12-06", partEcoulee: 92.6, devise: "CAD",
  frequence: "MENSUELLE", seuils: { avertissement: 5, critique: 10 }, indicateurs: { budgetAnnuel: 0, budgetAuJour: 0, realise: 0, engage: 0, aPayer: 0,
    debours: 0, disponible: 0, ecartPourcentage: null, statut: "SANS_BUDGET" }, sites: [], periodes: [] };

function page<T>(elements: readonly T[], numero: number): PageBudgets<T> {
  return { elements: elements.slice((numero - 1) * TAILLE, numero * TAILLE), page: numero, totalPages: Math.max(1, Math.ceil(elements.length / TAILLE)),
    total: elements.length };
}

function invalide(champ: string, code: string): ErreurApi {
  return new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]);
}

function rejet(erreur: Error | undefined): Promise<never> | null {
  return erreur === undefined ? null : Promise.reject(erreur);
}

/** Doublure en mémoire du port : filtres comme l'API, refus par champ, écritures mémorisées pour les assertions. */
export class BudgetsMemoire implements BudgetsGateway {
  readonly consommations: FiltresBudgets[] = [];
  readonly previsionnels: { readonly semaine: string; readonly siteId: string }[] = [];
  readonly creations: SaisieBudget[] = [];
  readonly revisions: { readonly id: string; readonly montants: readonly string[]; readonly version: number }[] = [];
  readonly approbations: { readonly id: string; readonly version: number }[] = [];
  readonly debours: { readonly factureId: string; readonly saisie: SaisieDebours }[] = [];
  readonly saisiesPrevisionnel: { readonly siteId: string; readonly semaine: string; readonly montant: string }[] = [];
  readonly parametres: { readonly saisie: SaisieParametresBudget; readonly version: number }[] = [];
  readonly relances: string[] = [];
  readonly devisesTenue: { readonly devise: string; readonly parametres: ParametresDevise }[] = [];
  readonly ajoutsTaux: SaisieTauxChange[] = [];

  constructor(private readonly donnees: DonneesBudgets = {}) {}

  lireReferences(): Promise<ReferencesBudgets> {
    return rejet(this.donnees.panneReferences) ?? Promise.resolve(this.donnees.references ?? REFERENCES_BUDGETS_VIDES);
  }

  lireConsommation(filtres: FiltresBudgets): Promise<Consommation> {
    this.consommations.push(filtres);
    const consommation = this.donnees.consommation ?? SANS_DONNEES;
    return rejet(this.donnees.panneConsommation) ?? Promise.resolve({ ...consommation,
      sites: consommation.sites.filter((site) => filtres.siteId === "" || site.siteId === filtres.siteId) });
  }

  lirePrevisionnel(semaine: string, siteId: string): Promise<Previsionnel> {
    this.previsionnels.push({ semaine, siteId });
    const previsionnel = this.donnees.previsionnel ?? { du: "2026-10-26", au: "2026-12-06", siteId: null, estModifiable: false, semaines: [] };
    return rejet(this.donnees.pannePrevisionnel) ?? Promise.resolve(siteId === "" ? previsionnel : { ...previsionnel, siteId });
  }

  saisirPrevisionnel(siteId: string, semaine: string, montant: string): Promise<void> {
    if (montant.trim() === "") return Promise.reject(invalide("montant", "finance.previsionnel.montant-invalide"));
    this.saisiesPrevisionnel.push({ siteId, semaine, montant });
    return rejet(this.donnees.refusPrevisionnel) ?? Promise.resolve();
  }

  listerBudgets(filtre: FiltreListeBudgets, numero: number): Promise<PageBudgets<Budget>> {
    return rejet(this.donnees.panneListes) ?? Promise.resolve(page((this.donnees.budgets ?? [])
      .filter((budget) => (filtre.etat === "" || budget.etat === filtre.etat) && budget.exercice === filtre.exercice), numero));
  }

  lireBudget(id: string): Promise<DetailBudget> {
    const detail = (this.donnees.details ?? []).find((candidat) => candidat.budget.id === id);
    return detail === undefined ? Promise.reject(new ErreurApi(404, "finance.budget.introuvable")) : Promise.resolve(detail);
  }

  creerBudget(saisie: SaisieBudget): Promise<{ readonly id: string }> {
    if (saisie.siteId === "") return Promise.reject(invalide("siteId", "finance.site.introuvable"));
    if (!/^\d{4}$/.test(saisie.exercice.trim())) return Promise.reject(invalide("exercice", "finance.budget.exercice-invalide"));
    const vide = saisie.montants.findIndex((montant) => montant.trim() === "");
    if (vide >= 0) return Promise.reject(invalide(`montants[${String(vide)}]`, "finance.budget.montant-invalide"));
    if (saisie.du !== "" && saisie.au !== "" && saisie.au < saisie.du) return Promise.reject(invalide("du", "finance.budget.periode-invalide"));
    this.creations.push(saisie);
    return rejet(this.donnees.refusBudget) ?? Promise.resolve({ id: `b-${String(this.creations.length)}` });
  }

  reviserBudget(id: string, montants: readonly string[], version: number): Promise<void> {
    this.revisions.push({ id, montants, version });
    return rejet(this.donnees.refusBudget) ?? Promise.resolve();
  }

  approuverBudget(id: string, version: number): Promise<void> {
    this.approbations.push({ id, version });
    return rejet(this.donnees.refusApprobation) ?? Promise.resolve();
  }

  listerEcritures(filtre: FiltreEcritures, numero: number): Promise<PageBudgets<Ecriture>> {
    return rejet(this.donnees.panneListes) ?? Promise.resolve(page((this.donnees.ecritures ?? [])
      .filter((ecriture) => filtre.nature === "" || ecriture.nature === filtre.nature), numero));
  }

  listerComptesAPayer(_exercice: number, siteId: string, numero: number): Promise<PageBudgets<CompteAPayer>> {
    return rejet(this.donnees.panneListes) ?? Promise.resolve(page((this.donnees.comptes ?? [])
      .filter((compte) => siteId === "" || compte.siteId === siteId), numero));
  }

  saisirDebours(factureId: string, saisie: SaisieDebours): Promise<{ readonly id: string }> {
    if (saisie.montant.trim() === "") return Promise.reject(invalide("montant", "finance.debours.montant-invalide"));
    this.debours.push({ factureId, saisie });
    return rejet(this.donnees.refusDebours) ?? Promise.resolve({ id: `db-${String(this.debours.length)}` });
  }

  remplacerParametres(saisie: SaisieParametresBudget, version: number): Promise<void> {
    this.parametres.push({ saisie, version });
    return rejet(this.donnees.refusParametres) ?? Promise.resolve();
  }

  listerImputations(etat: EtatImputation | "", numero: number): Promise<PageBudgets<ImputationEnReprise>> {
    return rejet(this.donnees.panneListes) ?? Promise.resolve(page((this.donnees.imputations ?? [])
      .filter((imputation) => etat === "" || imputation.etat === etat), numero));
  }

  relancerImputation(id: string): Promise<void> {
    this.relances.push(id);
    return rejet(this.donnees.refusRelance) ?? Promise.resolve();
  }

  lireDevises(): Promise<ParametresDevise> {
    return rejet(this.donnees.panneDevises) ?? Promise.resolve(this.donnees.devises ?? { deviseTenue: "CAD", seuilApprobation: null, version: 0 });
  }

  remplacerDeviseTenue(devise: string, parametres: ParametresDevise): Promise<void> {
    if (!/^[A-Za-z]{3}$/.test(devise.trim())) return Promise.reject(invalide("deviseTenue", "finance.facture.devise-invalide"));
    this.devisesTenue.push({ devise, parametres });
    return rejet(this.donnees.refusDeviseTenue) ?? Promise.resolve();
  }

  listerTauxChange(devise: string, numero: number): Promise<PageBudgets<TauxChange>> {
    return rejet(this.donnees.panneListes) ?? Promise.resolve(page((this.donnees.taux ?? [])
      .filter((taux) => devise === "" || taux.devise === devise), numero));
  }

  ajouterTauxChange(saisie: SaisieTauxChange): Promise<{ readonly id: string }> {
    if (saisie.dateEffet === "") return Promise.reject(invalide("dateEffet", "finance.taux.date-requise"));
    this.ajoutsTaux.push(saisie);
    return Promise.resolve({ id: `t-${String(this.ajoutsTaux.length)}` });
  }
}
