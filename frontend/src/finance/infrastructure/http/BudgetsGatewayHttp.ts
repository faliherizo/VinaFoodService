import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { BudgetsGateway } from "../../application/port/BudgetsGateway";
import type {
  Budget, EtatImputation, ImputationEnReprise, CompteAPayer, Consommation, DetailBudget, Ecriture, FiltreEcritures, FiltreListeBudgets, FiltresBudgets, PageBudgets, Previsionnel,
  ParametresDevise, ReferencesBudgets, SaisieBudget, SaisieDebours, SaisieParametresBudget, SaisieTauxChange, TauxChange,
} from "../../domaine/modele/Budgets";
import type {
  BudgetDto, CompteAPayerDto, ImputationEnRepriseDto, ConsommationDto, DetailBudgetDto, EcritureDto, PageBudgetsDto, ParametresDeviseDto, PrevisionnelDto, ReferencesBudgetsDto,
  TauxChangeDto,
} from "../dto/BudgetsDto";
import {
  versBudget, versConsommation, versCorpsBudget, versCorpsDebours, versCorpsParametresBudget, versCorpsRevision, versDetailBudget, versEcriture,
  versCorpsDeviseTenue, versCorpsTauxChange, versPageBudgets, versPrevisionnel, versReferencesBudgets, versTauxChange,
} from "../mappeur/mappeurBudgets";
import { nombreSaisi } from "../mappeur/mappeurFinance";

const FINANCE = "/api/v1/finance";
const BUDGETS = `${FINANCE}/budgets`;
const TAUX_CHANGE = `${FINANCE}/taux-change`;
/** Taille des pages : celle des listes de l'interface. */
const TAILLE = "20";

function requete(parametres: Readonly<Record<string, string>>): string {
  return new URLSearchParams(Object.entries(parametres).filter(([, valeur]) => valeur !== "")).toString();
}

function budget(id: string, action = ""): string {
  return `${BUDGETS}/${encodeURIComponent(id)}${action}`;
}

export class BudgetsGatewayHttp implements BudgetsGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireReferences(): Promise<ReferencesBudgets> {
    return versReferencesBudgets(await this.http.lire<ReferencesBudgetsDto>(`${BUDGETS}/references`));
  }

  async lireConsommation(filtres: FiltresBudgets): Promise<Consommation> {
    const parametres = requete({ exercice: String(filtres.exercice), siteId: filtres.siteId, prestataireId: filtres.prestataireId,
      frequence: filtres.frequence });
    return versConsommation(await this.http.lire<ConsommationDto>(`${BUDGETS}/consommation?${parametres}`));
  }

  async lirePrevisionnel(semaine: string, siteId: string): Promise<Previsionnel> {
    return versPrevisionnel(await this.http.lire<PrevisionnelDto>(`${BUDGETS}/previsionnel?${requete({ semaine, siteId })}`));
  }

  async saisirPrevisionnel(siteId: string, semaine: string, montant: string): Promise<void> {
    await this.http.remplacer<unknown>(`${BUDGETS}/previsionnel/${encodeURIComponent(siteId)}/${encodeURIComponent(semaine)}`,
      { montant: nombreSaisi(montant) });
  }

  async listerBudgets(filtre: FiltreListeBudgets, page: number): Promise<PageBudgets<Budget>> {
    const parametres = requete({ exercice: String(filtre.exercice), siteId: filtre.siteId, etat: filtre.etat, page: String(page), taille: TAILLE });
    return versPageBudgets(await this.http.lire<PageBudgetsDto<BudgetDto>>(`${BUDGETS}?${parametres}`), versBudget);
  }

  async lireBudget(id: string): Promise<DetailBudget> {
    return versDetailBudget(await this.http.lire<DetailBudgetDto>(budget(id)));
  }

  async creerBudget(saisie: SaisieBudget): Promise<{ readonly id: string }> {
    const cree = await this.http.envoyer<{ readonly id: string }>(BUDGETS, versCorpsBudget(saisie));
    return { id: cree.id };
  }

  async reviserBudget(id: string, montants: readonly string[], version: number): Promise<void> {
    await this.http.remplacer<unknown>(budget(id), versCorpsRevision(montants), version);
  }

  async approuverBudget(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(budget(id, "/approbation"), undefined, version);
  }

  async listerEcritures(filtre: FiltreEcritures, page: number): Promise<PageBudgets<Ecriture>> {
    const parametres = requete({ exercice: String(filtre.exercice), siteId: filtre.siteId, nature: filtre.nature, page: String(page), taille: TAILLE });
    return versPageBudgets(await this.http.lire<PageBudgetsDto<EcritureDto>>(`${BUDGETS}/ecritures?${parametres}`), versEcriture);
  }

  async listerComptesAPayer(exercice: number, siteId: string, page: number): Promise<PageBudgets<CompteAPayer>> {
    const parametres = requete({ exercice: String(exercice), siteId, page: String(page), taille: TAILLE });
    return versPageBudgets(await this.http.lire<PageBudgetsDto<CompteAPayerDto>>(`${BUDGETS}/comptes-a-payer?${parametres}`),
      (compte) => ({ ...compte }));
  }

  async saisirDebours(factureId: string, saisie: SaisieDebours): Promise<{ readonly id: string }> {
    const cree = await this.http.envoyer<{ readonly id: string }>(`${BUDGETS}/comptes-a-payer/${encodeURIComponent(factureId)}/debours`,
      versCorpsDebours(saisie));
    return { id: cree.id };
  }

  async remplacerParametres(saisie: SaisieParametresBudget, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${BUDGETS}/parametres`, versCorpsParametresBudget(saisie), version);
  }

  async listerImputations(etat: EtatImputation | "", page: number): Promise<PageBudgets<ImputationEnReprise>> {
    const parametres = requete({ etat, page: String(page), taille: TAILLE });
    return versPageBudgets(await this.http.lire<PageBudgetsDto<ImputationEnRepriseDto>>(`${BUDGETS}/imputations?${parametres}`),
      (imputation) => ({ ...imputation }));
  }

  async relancerImputation(id: string): Promise<void> {
    await this.http.envoyer<unknown>(`${BUDGETS}/imputations/${encodeURIComponent(id)}/relance`, undefined);
  }

  async lireDevises(): Promise<ParametresDevise> {
    const dto = await this.http.lire<ParametresDeviseDto>(`${FINANCE}/parametres`);
    return { deviseTenue: dto.deviseTenue, seuilApprobation: dto.seuilApprobation, version: dto.version };
  }

  async remplacerDeviseTenue(devise: string, parametres: ParametresDevise): Promise<void> {
    await this.http.remplacer<unknown>(`${FINANCE}/parametres`, versCorpsDeviseTenue(devise, parametres), parametres.version);
  }

  async listerTauxChange(devise: string, page: number): Promise<PageBudgets<TauxChange>> {
    const parametres = requete({ devise, page: String(page), taille: TAILLE });
    return versPageBudgets(await this.http.lire<PageBudgetsDto<TauxChangeDto>>(`${TAUX_CHANGE}?${parametres}`), versTauxChange);
  }

  async ajouterTauxChange(saisie: SaisieTauxChange): Promise<{ readonly id: string }> {
    const cree = await this.http.envoyer<{ readonly id: string }>(TAUX_CHANGE, versCorpsTauxChange(saisie));
    return { id: cree.id };
  }
}
