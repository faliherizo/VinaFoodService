import type {
  Budget, Consommation, ConsommationSite, DetailBudget, Ecriture, EtatBudget, Frequence, MontantsConsommation, NatureEcriture, PageBudgets,
  ParametresDevise, Previsionnel, ReferencesBudgets, SaisieBudget, SaisieDebours, SaisieParametresBudget, SaisieTauxChange, SourceTaux,
  StatutBudget, TauxChange,
} from "../../domaine/modele/Budgets";
import type {
  BudgetDto, ConsommationDto, ConsommationSiteDto, DetailBudgetDto, EcritureDto, MontantsConsommationDto, PageBudgetsDto, PrevisionnelDto,
  ReferencesBudgetsDto, TauxChangeDto,
} from "../dto/BudgetsDto";
import { nombreSaisi } from "./mappeurFinance";

export function versReferencesBudgets(dto: ReferencesBudgetsDto): ReferencesBudgets {
  const { donneesComptables } = dto;
  return { ...dto, sites: dto.sites.map((site) => ({ ...site })), prestataires: dto.prestataires.map((prestataire) => ({ ...prestataire })),
    frequences: dto.frequences.map((frequence) => frequence as Frequence), parametres: { ...dto.parametres },
    donneesComptables: { connecteurActif: donneesComptables.connecteurActif, dernierChargement: donneesComptables.dernierChargement ?? null,
      dernierEchec: donneesComptables.dernierEchec ?? null, enRetard: donneesComptables.enRetard } };
}

function versMontants(dto: MontantsConsommationDto): MontantsConsommation {
  return { budgetAnnuel: dto.budgetAnnuel, budgetAuJour: dto.budgetAuJour, realise: dto.realise, engage: dto.engage, aPayer: dto.aPayer,
    debours: dto.debours, disponible: dto.disponible, ecartPourcentage: dto.ecartPourcentage, statut: dto.statut as StatutBudget };
}

function versSite(dto: ConsommationSiteDto): ConsommationSite {
  return { ...versMontants(dto), siteId: dto.siteId, siteCode: dto.siteCode, siteNom: dto.siteNom, prestataireId: dto.prestataireId,
    prestataireNom: dto.prestataireNom, budgetId: dto.budgetId, etatBudget: dto.etatBudget as EtatBudget | null,
    parts: dto.parts.map((part) => ({ ...part, etatBudget: part.etatBudget as EtatBudget, statut: part.statut as StatutBudget })),
    nonAttribue: { realise: dto.nonAttribueRealise, engage: dto.nonAttribueEngage } };
}

export function versConsommation(dto: ConsommationDto): Consommation {
  return { exercice: dto.exercice, du: dto.du, au: dto.au, aujourdhui: dto.aujourdhui, partEcoulee: dto.partEcoulee, devise: dto.devise,
    frequence: dto.frequence as Frequence, seuils: { ...dto.seuils }, indicateurs: versMontants(dto.indicateurs), sites: dto.sites.map(versSite),
    periodes: dto.periodes.map((periode) => ({ ...periode })) };
}

export function versPrevisionnel(dto: PrevisionnelDto): Previsionnel {
  return { ...dto, semaines: dto.semaines.map((semaine) => ({ ...semaine, source: semaine.source === "SAISI" ? "SAISI" : "CALCULE",
    facteurs: { ...semaine.facteurs } })) };
}

export function versBudget(dto: BudgetDto): Budget {
  return { ...dto, etat: dto.etat as EtatBudget };
}

export function versDetailBudget(dto: DetailBudgetDto): DetailBudget {
  return { budget: versBudget(dto.budget), montants: [...dto.montants], montantsApprouves: dto.montantsApprouves === null ? null : [...dto.montantsApprouves],
    revisions: dto.revisions.map((revision) => ({ ...revision })) };
}

export function versEcriture(dto: EcritureDto): Ecriture {
  return { ...dto, nature: dto.nature as NatureEcriture };
}

export function versPageBudgets<D, M>(dto: PageBudgetsDto<D>, conversion: (element: D) => M): PageBudgets<M> {
  return { elements: dto.elements.map(conversion), page: dto.page, totalPages: dto.totalPages, total: dto.total };
}

function texteOuNull(saisie: string): string | null {
  return saisie.trim() === "" ? null : saisie.trim();
}

/** Exercice et montants envoyés en nombres ; un champ vide part `null` et le serveur le nomme (une borne vide : celle de l'affectation). */
export function versCorpsBudget(saisie: SaisieBudget): unknown {
  return { siteId: texteOuNull(saisie.siteId), prestataireId: texteOuNull(saisie.prestataireId), exercice: nombreSaisi(saisie.exercice),
    montants: saisie.montants.map(nombreSaisi), du: texteOuNull(saisie.du), au: texteOuNull(saisie.au) };
}

export function versCorpsRevision(montants: readonly string[]): unknown {
  return { montants: montants.map(nombreSaisi) };
}

export function versCorpsDebours(saisie: SaisieDebours): unknown {
  return { date: texteOuNull(saisie.date), montant: nombreSaisi(saisie.montant), reference: texteOuNull(saisie.reference) };
}

export function versCorpsParametresBudget(saisie: SaisieParametresBudget): unknown {
  return { seuilAvertissement: nombreSaisi(saisie.seuilAvertissement), seuilCritique: nombreSaisi(saisie.seuilCritique) };
}

export function versTauxChange(dto: TauxChangeDto): TauxChange {
  return { ...dto, source: dto.source as SourceTaux };
}

/** Saisie d'un taux : devise en majuscules, taux vide envoyé nul pour que le serveur nomme le champ. */
export function versCorpsTauxChange(saisie: SaisieTauxChange): unknown {
  return { devise: saisie.devise.trim().toUpperCase(), dateEffet: saisie.dateEffet === "" ? null : saisie.dateEffet,
    taux: nombreSaisi(saisie.taux) };
}

/** Le seuil est renvoyé tel quel : absent, le serveur le retirerait. */
export function versCorpsDeviseTenue(devise: string, parametres: ParametresDevise): unknown {
  return { seuilApprobation: parametres.seuilApprobation, deviseTenue: devise.trim().toUpperCase() };
}
