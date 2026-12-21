import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { FinanceGateway } from "../finance/application/port/FinanceGateway";
import type {
  DetailTransfert, LotTransfert, ObjetTransferable, PageListe, ParametresFinance, ReferencesFinance, SaisieReception, SaisieTransfert, SensTransferts,
  Transfert, TransfertCree,
} from "../finance/domaine/modele/Finance";

const TAILLE = 10;

/** Données servies par la doublure (fictives). */
export interface DonneesFinance {
  readonly references?: ReferencesFinance;
  readonly transferts?: readonly Transfert[];
  readonly details?: readonly DetailTransfert[];
  readonly denrees?: readonly ObjetTransferable[];
  readonly mets?: readonly ObjetTransferable[];
  readonly parametres?: ParametresFinance;
  /** Lots en stock par denrée (VF-58). */
  readonly lots?: Readonly<Record<string, readonly LotTransfert[]>>;
  /** La lecture des lots échoue de cette erreur. */
  readonly panneLots?: Error;
  /** Les références ne se lisent pas. */
  readonly panneReferences?: Error;
  /** L'envoi, la décision ou la réception échouent de cette erreur. */
  readonly refusEnvoi?: Error;
  readonly refusDecision?: Error;
  readonly refusReception?: Error;
  readonly refusAnnulation?: Error;
  /** Les listes de transferts, la lecture ou le remplacement des paramètres échouent de cette erreur. */
  readonly panneTransferts?: Error;
  readonly panneParametres?: Error;
  readonly refusParametres?: Error;
}

export const REFERENCES_FINANCE_VIDES: ReferencesFinance = { typesCharge: [], unites: [], sites: [], seuilApprobation: null,
  cataloguesManquants: ["finance.types-charge-interne", "catalogue.unites"] };

function page<T>(elements: readonly T[], numero: number): PageListe<T> {
  return { elements: elements.slice((numero - 1) * TAILLE, numero * TAILLE), page: numero,
    totalPages: Math.max(1, Math.ceil(elements.length / TAILLE)), total: elements.length };
}

function retenu(transfert: Transfert, siteId: string, sens: SensTransferts): boolean {
  if (sens === "RECUS") return transfert.siteBeneficiaireId === siteId;
  return transfert.siteEmetteurId === siteId && (sens === "ENVOYES" || transfert.etat === "A_APPROUVER");
}

/**
 * Doublure en mémoire du port finance : listes filtrées par site et sens comme l'API, refus par champ d'un envoi incomplet,
 * écritures mémorisées pour les assertions.
 */
export class FinanceMemoire implements FinanceGateway {
  readonly envois: SaisieTransfert[] = [];
  readonly decisions: { readonly id: string; readonly version: number; readonly motifRefus?: string }[] = [];
  readonly receptions: { readonly id: string; readonly saisie: SaisieReception; readonly version: number }[] = [];
  readonly seuils: { readonly seuil: string; readonly version: number }[] = [];
  readonly annulations: { readonly id: string; readonly motif: string; readonly version: number }[] = [];
  private transferts: Transfert[];

  constructor(private readonly donnees: DonneesFinance = {}) {
    this.transferts = [...(donnees.transferts ?? [])];
  }

  lireReferences(): Promise<ReferencesFinance> {
    if (this.donnees.panneReferences !== undefined) return Promise.reject(this.donnees.panneReferences);
    return Promise.resolve(this.donnees.references ?? REFERENCES_FINANCE_VIDES);
  }

  rechercherDenrees(texte: string): Promise<readonly ObjetTransferable[]> {
    return Promise.resolve((this.donnees.denrees ?? []).filter((denree) => denree.nom.toLowerCase().includes(texte.toLowerCase())));
  }

  listerMets(numero: number): Promise<PageListe<ObjetTransferable>> {
    return Promise.resolve(page(this.donnees.mets ?? [], numero));
  }

  listerTransferts(siteId: string, sens: SensTransferts, numero: number): Promise<PageListe<Transfert>> {
    if (this.donnees.panneTransferts !== undefined) return Promise.reject(this.donnees.panneTransferts);
    return Promise.resolve(page(this.transferts.filter((transfert) => retenu(transfert, siteId, sens)), numero));
  }

  lireTransfert(id: string): Promise<DetailTransfert> {
    const detail = (this.donnees.details ?? []).find((candidat) => candidat.transfert.id === id);
    return detail === undefined ? Promise.reject(new ErreurApi(404, "finance.transfert.introuvable")) : Promise.resolve(detail);
  }

  envoyer(saisie: SaisieTransfert): Promise<TransfertCree> {
    if (this.donnees.refusEnvoi !== undefined) return Promise.reject(this.donnees.refusEnvoi);
    const erreurs = [...(saisie.siteBeneficiaireId === "" ? [{ champ: "siteBeneficiaireId", code: "finance.transfert.site-invalide" }] : []),
      ...(saisie.typeChargeId === "" ? [{ champ: "typeChargeId", code: "finance.transfert.type-charge-invalide" }] : [])];
    if (erreurs.length > 0) return Promise.reject(new ErreurApi(400, "commun.validation.invalide", erreurs));
    this.envois.push(saisie);
    return Promise.resolve({ id: `t-${String(this.envois.length)}`, numero: `T-2026-${String(this.envois.length).padStart(4, "0")}`, etat: "EN_TRANSIT" });
  }

  approuver(id: string, version: number): Promise<void> {
    return this.decider({ id, version }, "EN_TRANSIT");
  }

  refuser(id: string, motif: string, version: number): Promise<void> {
    if (motif.trim() === "") {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "motif", code: "finance.transfert.motif-invalide" }]));
    }
    return this.decider({ id, version, motifRefus: motif }, "REFUSE");
  }

  recevoir(id: string, saisie: SaisieReception, version: number): Promise<void> {
    if (this.donnees.refusReception !== undefined) return Promise.reject(this.donnees.refusReception);
    this.receptions.push({ id, saisie, version });
    this.changerEtat(id, "RECU");
    return Promise.resolve();
  }

  annuler(id: string, motif: string, version: number): Promise<void> {
    if (this.donnees.refusAnnulation !== undefined) return Promise.reject(this.donnees.refusAnnulation);
    if (motif.trim() === "") {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "motif", code: "finance.transfert.motif-invalide" }]));
    }
    this.annulations.push({ id, motif, version });
    this.changerEtat(id, "ANNULE");
    return Promise.resolve();
  }

  listerLots(_siteId: string, denreeId: string): Promise<readonly LotTransfert[]> {
    if (this.donnees.panneLots !== undefined) return Promise.reject(this.donnees.panneLots);
    return Promise.resolve(this.donnees.lots?.[denreeId] ?? []);
  }

  lireParametres(): Promise<ParametresFinance> {
    if (this.donnees.panneParametres !== undefined) return Promise.reject(this.donnees.panneParametres);
    return Promise.resolve(this.donnees.parametres ?? { seuilApprobation: null, version: 0 });
  }

  remplacerParametres(seuil: string, version: number): Promise<void> {
    if (this.donnees.refusParametres !== undefined) return Promise.reject(this.donnees.refusParametres);
    this.seuils.push({ seuil, version });
    return Promise.resolve();
  }

  private decider(decision: { readonly id: string; readonly version: number; readonly motifRefus?: string }, etat: Transfert["etat"]): Promise<void> {
    if (this.donnees.refusDecision !== undefined) return Promise.reject(this.donnees.refusDecision);
    this.decisions.push(decision);
    this.changerEtat(decision.id, etat);
    return Promise.resolve();
  }

  private changerEtat(id: string, etat: Transfert["etat"]): void {
    this.transferts = this.transferts.map((transfert) => (transfert.id === id ? { ...transfert, etat } : transfert));
  }
}
