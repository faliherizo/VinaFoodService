import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { ConnecteurFinancierGateway } from "../integration/application/port/ConnecteurFinancierGateway";
import type {
  ChargementComptable, ConnecteurFinancier, Correspondance, EnvoiComptable, EtatEnvoiComptable, LigneRejetee, ObjetInterne, PageListe,
  ProfilOData, ReglageFinancier, TypeChargement, TypeCorrespondance,
} from "../integration/domaine/modele/ConnecteurFinancier";
import type { ResultatTirage } from "../integration/domaine/modele/Echanges";

const TAILLE = 10;

export const SITE_CAMP: ObjetInterne = { id: "site-camp", code: "CAMP-NORD", nom: "Camp du nord" };
export const FOURNISSEUR_NORD_COMPTABLE: ObjetInterne = { id: "frn-nord", code: "DENREES-NORD", nom: "Denrées du nord" };

export const CONNECTEUR_FINANCIER: ConnecteurFinancier = {
  reglage: { protocole: "sap-btp-odata", adresse: "https://comptabilite-fictive.example/odata/v4", jeton: "https://jetons-fictifs.example/oauth/token",
    secret: "sap-btp-client", capacites: ["BUDGETS", "FACTURES", "PAIEMENTS", "ENGAGEMENTS", "DEMANDES"], frequenceBudgetsHeures: 24,
    frequenceFacturesHeures: 168, actif: true },
  sante: { dernierSucces: "2026-11-25T05:00:00Z", dernierEchec: "2026-11-26T05:00:00Z", dernierCode: "integration.comptable.refus-systeme",
    echecsConsecutifs: 1, ouvertJusqua: null },
  prochains: { budgets: "2026-12-07T05:00:00Z", factures: "2026-12-10T05:00:00Z", paiements: "2026-12-10T05:00:00Z" },
  fraicheur: { dernierChargement: "2026-11-25T05:00:00Z", dernierEchec: "2026-11-26T05:00:00Z", enRetard: true },
  version: 2,
};

export const ENVOI_ENGAGEMENT_ABANDONNE: EnvoiComptable = { id: "envc-1", type: "ENGAGEMENT", reference: "C-2026-0042", etat: "ABANDONNE",
  essais: 6, prochainEssai: null, dernierCode: "integration.comptable.fournisseur-inconnu", programmeLe: "2026-12-05T10:00:00Z", envoyeLe: null };
export const ENVOI_DEMANDE_ENVOYEE: EnvoiComptable = { id: "envc-2", type: "DEMANDE_CREDIT", reference: "C-2026-0041", etat: "ENVOYE",
  essais: 1, prochainEssai: null, dernierCode: null, programmeLe: "2026-12-04T10:00:00Z", envoyeLe: "2026-12-04T10:00:05Z" };

export const CHARGEMENT_BUDGETS: ChargementComptable = { id: "chg-1", type: "BUDGETS", declenchement: "PLANIFIE",
  fin: "2026-11-25T05:00:00Z", echec: null, lues: 4, importees: 1, dejaPresentes: 1, rejetees: 2 };
export const REJET_BUDGET: LigneRejetee = { rang: 3, reference: "BUD-2026-CC99", motif: "integration.comptable.centre-couts-inconnu" };
export const REJET_SANS_REFERENCE: LigneRejetee = { rang: 4, reference: null, motif: "integration.comptable.reference-requise" };
/** Profil par défaut (hypothèses H1 à H6 de VF-27), en version 0. */
export const PROFIL_ODATA_DEFAUT: ProfilOData = {
  collections: { BUDGETS: "Budgets", FACTURES: "SupplierInvoices", LIGNES_FACTURE: "Items", PAIEMENTS: "SupplierPayments",
    ENGAGEMENTS: "Commitments", DEMANDES: "CreditChargeRequests" },
  champs: { DOCUMENT: "Document", CENTRE_COUTS: "CostCenter", EXERCICE: "FiscalYear", MONTANTS_MENSUELS: "MonthlyAmounts",
    DEVISE: "Currency", FOURNISSEUR: "Supplier", NUMERO_FACTURE: "InvoiceNumber", DATE_FACTURE: "DocumentDate", COMMANDE: "PurchaseOrder",
    ARTICLE: "Material", QUANTITE: "Quantity", PRIX_NET: "NetPrice", DATE_PAIEMENT: "PaymentDate", MONTANT: "Amount",
    REFERENCE: "Reference", NATURE: "Nature", DATE_IMPUTATION: "PostingDate" },
  filtreIncremental: "LastChangeDateTime",
  envoiSecret: "BASIC",
  version: 0,
};
const NOM_ODATA = /^[A-Za-z_][A-Za-z0-9_]{0,127}$/u;
const CODE_COMPTABLE = /^[A-Za-z0-9][A-Za-z0-9._/-]{0,39}$/;

function page<T>(elements: readonly T[], numero: number): PageListe<T> {
  return { elements: elements.slice((numero - 1) * TAILLE, numero * TAILLE), page: numero,
    totalPages: Math.max(1, Math.ceil(elements.length / TAILLE)), total: elements.length };
}

/** Contenu initial ; `connecteur` nul : aucun connecteur réglé ; `panne` fait échouer les lectures. */
export interface ContenuConnecteurFinancier {
  readonly connecteur?: ConnecteurFinancier | null;
  readonly panne?: Error;
}

/** Doublure en mémoire : mêmes refus que l'API (409 de version, secret requis hors démonstration, envoi non relançable). */
export class ConnecteurFinancierMemoire implements ConnecteurFinancierGateway {
  private connecteur: ConnecteurFinancier | null;
  private correspondances: Correspondance[] = [{ type: "CENTRE_COUTS", code: "CC-100", interne: SITE_CAMP.id }];
  private envois: EnvoiComptable[] = [ENVOI_ENGAGEMENT_ABANDONNE, ENVOI_DEMANDE_ENVOYEE];
  private chargements: ChargementComptable[] = [CHARGEMENT_BUDGETS];
  private readonly panne: Error | undefined;
  readonly reglages: { reglage: ReglageFinancier; version: number }[] = [];
  readonly charges: TypeChargement[] = [];
  readonly complets: boolean[] = [];
  profil: ProfilOData = PROFIL_ODATA_DEFAUT;
  /** Résultat du prochain essai de connexion. */
  prochainEssai: ResultatTirage = { type: "TEST", resultat: "SUCCES", code: null, lignes: null, enQuarantaine: null };
  /** Code d'échec du prochain chargement ; `null` : il réussit. */
  prochainEchec: string | null = null;
  /** Vrai : la lecture d'une quarantaine échoue. */
  rejetsIndisponibles = false;

  constructor(contenu: ContenuConnecteurFinancier = {}) {
    this.connecteur = contenu.connecteur === undefined ? CONNECTEUR_FINANCIER : contenu.connecteur;
    this.panne = contenu.panne;
  }

  private verifier(): void {
    if (this.panne !== undefined) throw this.panne;
  }

  lireConnecteur(): Promise<ConnecteurFinancier | null> {
    this.verifier();
    return Promise.resolve(this.connecteur);
  }

  listerProtocoles(): Promise<readonly string[]> {
    return Promise.resolve(["demonstration", "sap-btp-odata"]);
  }

  regler(reglage: ReglageFinancier, version: number): Promise<ConnecteurFinancier> {
    if (version !== (this.connecteur?.version ?? 0)) {
      return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Paul Tremblay",
        modifieLe: "2026-12-06T12:00:00Z" }));
    }
    if (reglage.protocole !== "demonstration" && reglage.secret === null) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "secret", code: "integration.comptable.secret-requis" }]));
    }
    this.reglages.push({ reglage, version });
    this.connecteur = { ...(this.connecteur ?? CONNECTEUR_FINANCIER), reglage, version: version + 1 };
    return Promise.resolve(this.connecteur);
  }

  tester(): Promise<ResultatTirage> {
    return Promise.resolve(this.prochainEssai);
  }

  charger(type: TypeChargement, complet: boolean): Promise<ChargementComptable> {
    this.charges.push(type);
    this.complets.push(complet);
    const chargement: ChargementComptable = { ...CHARGEMENT_BUDGETS, id: `chg-${String(this.chargements.length + 1)}`, type,
      declenchement: "MANUEL", fin: "2026-12-06T14:00:00Z", echec: this.prochainEchec, rejetees: 0, lues: 2, importees: 2, dejaPresentes: 0 };
    this.chargements = [chargement, ...this.chargements];
    return Promise.resolve(chargement);
  }

  listerCorrespondances(type: TypeCorrespondance | "", numero: number): Promise<PageListe<Correspondance>> {
    this.verifier();
    return Promise.resolve(page(this.correspondances.filter((correspondance) => type === "" || correspondance.type === type), numero));
  }

  definirCorrespondance(correspondance: Correspondance): Promise<void> {
    if (!CODE_COMPTABLE.test(correspondance.code)) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "code", code: "integration.comptable.code-invalide" }]));
    }
    this.correspondances = [...this.correspondances.filter((existante) => existante.type !== correspondance.type
      || existante.code !== correspondance.code), correspondance];
    return Promise.resolve();
  }

  retirerCorrespondance(type: TypeCorrespondance, code: string): Promise<void> {
    this.correspondances = this.correspondances.filter((existante) => existante.type !== type || existante.code !== code);
    return Promise.resolve();
  }

  listerObjets(type: TypeCorrespondance): Promise<readonly ObjetInterne[]> {
    const objets: Readonly<Record<TypeCorrespondance, readonly ObjetInterne[]>> = { CENTRE_COUTS: [SITE_CAMP],
      FOURNISSEUR: [FOURNISSEUR_NORD_COMPTABLE], ARTICLE: [] };
    return Promise.resolve(objets[type]);
  }

  listerEnvois(etat: EtatEnvoiComptable | "", numero: number): Promise<PageListe<EnvoiComptable>> {
    this.verifier();
    return Promise.resolve(page(this.envois.filter((envoi) => etat === "" || envoi.etat === etat), numero));
  }

  relancerEnvoi(id: string): Promise<void> {
    const envoi = this.envois.find((candidat) => candidat.id === id);
    if (envoi?.etat !== "ABANDONNE") return Promise.reject(new ErreurApi(409, "integration.echanges.envoi-non-relancable"));
    this.envois = this.envois.map((candidat) => candidat.id === id
      ? { ...candidat, etat: "EN_ATTENTE", essais: 0, prochainEssai: "2026-12-06T14:00:00Z" } : candidat);
    return Promise.resolve();
  }

  listerChargements(numero: number): Promise<PageListe<ChargementComptable>> {
    this.verifier();
    return Promise.resolve(page(this.chargements, numero));
  }

  listerRejets(chargement: string, numero: number): Promise<PageListe<LigneRejetee>> {
    if (this.rejetsIndisponibles) return Promise.reject(new ErreurApi(404, "integration.comptable.chargement-introuvable"));
    return Promise.resolve(page(chargement === CHARGEMENT_BUDGETS.id ? [REJET_BUDGET, REJET_SANS_REFERENCE] : [], numero));
  }

  lireProfilOData(): Promise<ProfilOData> {
    return Promise.resolve(this.profil);
  }

  /** Mêmes refus que l'API : version dépassée (409), nom qui n'est pas un identifiant OData (400, champ nommé). */
  remplacerProfilOData(profil: ProfilOData): Promise<ProfilOData> {
    if (profil.version !== this.profil.version) {
      return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", []));
    }
    const invalides = Object.entries(profil.collections).filter(([, nom]) => !NOM_ODATA.test(nom))
      .map(([code]) => ({ champ: `collections.${code}`, code: "integration.profil.nom-invalide" }));
    if (invalides.length > 0) return Promise.reject(new ErreurApi(400, "commun.validation.invalide", invalides));
    this.profil = { ...profil, version: profil.version + 1 };
    return Promise.resolve(this.profil);
  }
}
