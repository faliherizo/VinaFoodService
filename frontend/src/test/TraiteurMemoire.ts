import { ErreurApi, type ErreurDeChamp } from "../commun/domaine/erreur/ErreursApi";
import type { TraiteurGateway } from "../traiteur/application/port/TraiteurGateway";
import type {
  CoutEstime, DecisionDemande, DemandeAExaminer, DemandeEstimation, Denree, DetailDemande, EtatDemande, ImputationTraiteur, MaDemande,
  Mets, NouvelleDemande, PageListe, ParametresTraiteur, ReferencesTraiteur, SaisieDemande, SaisieImputationTraiteur,
  SaisieParametresTraiteur,
} from "../traiteur/domaine/modele/Traiteur";

const INVALIDE = "commun.validation.invalide";
const TAILLE = 10;

function page<T>(elements: readonly T[], numero: number): PageListe<T> {
  return { elements: elements.slice((numero - 1) * TAILLE, numero * TAILLE), page: numero,
    totalPages: Math.max(1, Math.ceil(elements.length / TAILLE)), total: elements.length };
}

function refuser(erreurs: readonly ErreurDeChamp[]): void {
  if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
}

/** Mêmes refus par champ que l'API pour ce que le formulaire contrôle. */
function erreursSaisie(saisie: SaisieDemande): ErreurDeChamp[] {
  const personnes = Number(saisie.personnes);
  return [
    ...(saisie.typeTraiteurId === "" ? [{ champ: "typeTraiteurId", code: "traiteur.demande.type-inconnu" }] : []),
    ...(saisie.date === "" ? [{ champ: "date", code: "traiteur.demande.date-requise" }] : []),
    ...(saisie.heure === "" ? [{ champ: "heure", code: "traiteur.demande.heure-requise" }] : []),
    ...(!Number.isInteger(personnes) || personnes < 1 || personnes > 500
      ? [{ champ: "personnes", code: "traiteur.demande.personnes-invalides" }] : []),
    ...(saisie.lieu.trim() === "" ? [{ champ: "lieu", code: "traiteur.demande.lieu-invalide" }] : []),
    ...(saisie.courrielAvis.trim() !== "" && !saisie.consentementAvis
      ? [{ champ: "consentementAvis", code: "traiteur.avis.consentement-requis" }] : []),
  ];
}

/** Données servies par la doublure. */
export interface DonneesTraiteur {
  readonly references?: ReferencesTraiteur;
  readonly mesDemandes?: readonly MaDemande[];
  readonly demandesSite?: readonly DemandeAExaminer[];
  readonly details?: readonly DetailDemande[];
  readonly mets?: readonly Mets[];
  readonly denrees?: readonly Denree[];
  readonly estimation?: CoutEstime;
  readonly parametres?: ParametresTraiteur;
  readonly imputation?: ImputationTraiteur;
  /** Erreurs imposées, par opération. */
  readonly pannes?: Readonly<Partial<Record<"references" | "mesDemandes" | "demandes" | "depot" | "modification" | "annulation"
    | "retraitAvis" | "decision" | "service" | "estimation" | "parametres" | "imputation", Error>>>;
}

export const REFERENCES_TRAITEUR: ReferencesTraiteur = {
  typesTraiteur: [{ id: "t-pause", code: "PAUSE_CAFE", libelles: { "fr-CA": "Pause-café", "en-CA": "Coffee break" }, estEnVigueur: true },
    { id: "t-bbq", code: "BBQ", libelles: { "fr-CA": "BBQ" }, estEnVigueur: true },
    { id: "t-retire", code: "RETIRE", libelles: { "fr-CA": "Type retiré" }, estEnVigueur: false }],
  unites: [{ id: "u-kg", code: "KG", libelles: { "fr-CA": "kg" }, estEnVigueur: true }],
  sites: [{ id: "s-lac", nom: "Camp Lac-Vert" }],
  delaiMinimalHeures: 72,
  avisCourrielResident: false,
  cataloguesManquants: [],
};

/** Doublure en mémoire : retient les écritures, applique la machine à états et les refus que l'écran contrôle. */
export class TraiteurMemoire implements TraiteurGateway {
  readonly depots: NouvelleDemande[] = [];
  readonly modifications: { demandeId: string; saisie: SaisieDemande }[] = [];
  readonly annulations: string[] = [];
  readonly retraitsAvis: string[] = [];
  readonly decisions: DecisionDemande[] = [];
  readonly services: string[] = [];
  readonly estimations: DemandeEstimation[] = [];
  readonly remplacements: { saisie: SaisieParametresTraiteur; version: number }[] = [];
  readonly remplacementsImputation: { saisie: SaisieImputationTraiteur; version: number }[] = [];
  readonly lectures: { siteId: string; etats: readonly EtatDemande[]; page: number }[] = [];
  private details: DetailDemande[];
  private parametres: ParametresTraiteur;
  private imputation: ImputationTraiteur;

  constructor(private readonly donnees: DonneesTraiteur = {}) {
    this.details = [...(donnees.details ?? [])];
    this.parametres = donnees.parametres ?? { delaiMinimalHeures: 72, avisCourrielResident: false, version: 0 };
    this.imputation = donnees.imputation ?? { categorie: "CONSOMMATION", forfaits: [], version: 0 };
  }

  private panne(operation: keyof NonNullable<DonneesTraiteur["pannes"]>): void {
    const erreur = this.donnees.pannes?.[operation];
    if (erreur !== undefined) throw erreur;
  }

  references(): Promise<ReferencesTraiteur> {
    return Promise.resolve().then(() => {
      this.panne("references");
      return this.donnees.references ?? REFERENCES_TRAITEUR;
    });
  }

  mesDemandes(numero: number): Promise<PageListe<MaDemande>> {
    return Promise.resolve().then(() => {
      this.panne("mesDemandes");
      return page(this.donnees.mesDemandes ?? [], numero);
    });
  }

  deposer(nouvelle: NouvelleDemande): Promise<string> {
    return Promise.resolve().then(() => {
      this.panne("depot");
      refuser([...(nouvelle.siteId === "" ? [{ champ: "siteId", code: "traiteur.demande.site-inconnu" }] : []),
        ...erreursSaisie(nouvelle)]);
      this.depots.push(nouvelle);
      return `d-${String(this.depots.length)}`;
    });
  }

  modifier(demandeId: string, saisie: SaisieDemande): Promise<void> {
    return Promise.resolve().then(() => {
      this.panne("modification");
      refuser(erreursSaisie(saisie));
      this.modifications.push({ demandeId, saisie });
    });
  }

  annuler(demandeId: string): Promise<void> {
    return Promise.resolve().then(() => {
      this.panne("annulation");
      this.annulations.push(demandeId);
    });
  }

  retirerAvis(demandeId: string): Promise<void> {
    return Promise.resolve().then(() => {
      this.panne("retraitAvis");
      this.retraitsAvis.push(demandeId);
    });
  }

  demandes(siteId: string, etats: readonly EtatDemande[], numero: number): Promise<PageListe<DemandeAExaminer>> {
    return Promise.resolve().then(() => {
      this.panne("demandes");
      this.lectures.push({ siteId, etats, page: numero });
      return page((this.donnees.demandesSite ?? []).filter((demande) => etats.includes(demande.etat)), numero);
    });
  }

  demande(demandeId: string): Promise<DetailDemande> {
    return Promise.resolve().then(() => {
      const detail = this.details.find((candidat) => candidat.id === demandeId);
      if (detail === undefined) throw new ErreurApi(404, "traiteur.demande.introuvable");
      return detail;
    });
  }

  private changerEtat(demandeId: string, etat: EtatDemande, message: string | null): void {
    this.details = this.details.map((detail) => (detail.id === demandeId ? { ...detail, etat, message } : detail));
  }

  decider(decision: DecisionDemande): Promise<void> {
    return Promise.resolve().then(() => {
      this.panne("decision");
      const message = decision.message.trim();
      refuser([...(decision.decision !== "ACCEPTER" && message.length < 2
        ? [{ champ: "message", code: "traiteur.decision.message-requis" }] : []),
      ...(decision.decision === "ACCEPTER" && decision.proposition.length === 0
        ? [{ champ: "proposition", code: "traiteur.decision.proposition-requise" }] : [])]);
      this.decisions.push(decision);
      const etats: Readonly<Record<DecisionDemande["decision"], EtatDemande>> = { ACCEPTER: "ACCEPTEE", REFUSER: "REFUSEE",
        DEMANDER_PRECISION: "PRECISION_DEMANDEE" };
      this.changerEtat(decision.demandeId, etats[decision.decision], message === "" ? null : message);
    });
  }

  servir(demandeId: string): Promise<void> {
    return Promise.resolve().then(() => {
      this.panne("service");
      this.services.push(demandeId);
      this.changerEtat(demandeId, "SERVIE", null);
    });
  }

  estimer(demande: DemandeEstimation): Promise<CoutEstime> {
    return Promise.resolve().then(() => {
      this.panne("estimation");
      this.estimations.push(demande);
      return this.donnees.estimation ?? { montant: 61.2, estPartiel: false };
    });
  }

  mets(numero: number): Promise<PageListe<Mets>> {
    return Promise.resolve(page(this.donnees.mets ?? [], numero));
  }

  denrees(texte: string): Promise<readonly Denree[]> {
    return Promise.resolve((this.donnees.denrees ?? []).filter((denree) => denree.nom.toLowerCase().includes(texte.toLowerCase())));
  }

  lireParametres(): Promise<ParametresTraiteur> {
    return Promise.resolve().then(() => {
      this.panne("parametres");
      return this.parametres;
    });
  }

  remplacerParametres(saisie: SaisieParametresTraiteur, version: number): Promise<void> {
    return Promise.resolve().then(() => {
      if (version !== this.parametres.version) {
        throw new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Autre administratrice",
          modifieLe: "2026-12-05T14:00:00Z" });
      }
      const delai = Number(saisie.delaiMinimalHeures);
      refuser(!Number.isInteger(delai) || delai < 0 || delai > 720
        ? [{ champ: "delaiMinimalHeures", code: "traiteur.parametres.delai-invalide" }] : []);
      this.remplacements.push({ saisie, version });
      this.parametres = { delaiMinimalHeures: delai, avisCourrielResident: saisie.avisCourrielResident, version: version + 1 };
    });
  }

  /** Une autre personne enregistre les paramètres entre la lecture et l'écriture (essai du conflit). */
  modifierParAutrui(delaiMinimalHeures: number): void {
    this.parametres = { ...this.parametres, delaiMinimalHeures, version: this.parametres.version + 1 };
  }

  lireImputation(): Promise<ImputationTraiteur> {
    return Promise.resolve().then(() => {
      this.panne("imputation");
      return this.imputation;
    });
  }

  /** Mêmes refus que l'API : version lue, forfait de 0 à 1 000 au cent, nommé à son rang. */
  remplacerImputation(saisie: SaisieImputationTraiteur, version: number): Promise<void> {
    return Promise.resolve().then(() => {
      if (version !== this.imputation.version) {
        throw new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Autre administratrice",
          modifieLe: "2026-12-05T14:00:00Z" });
      }
      const montants = saisie.forfaits.map((forfait) => forfait.montantParPersonne.trim() === "" ? 0
        : Number(forfait.montantParPersonne.replace(",", ".")));
      refuser(montants.flatMap((montant, rang) => !Number.isFinite(montant) || montant < 0 || montant > 1000
        || Math.round(montant * 100) !== montant * 100
        ? [{ champ: `forfaits[${String(rang)}].montantParPersonne`, code: "traiteur.imputation.forfait-invalide" }] : []));
      this.remplacementsImputation.push({ saisie, version });
      this.imputation = { categorie: saisie.categorie, version: version + 1,
        forfaits: saisie.forfaits.map((forfait, rang) => ({ typeTraiteurId: forfait.typeTraiteurId, montantParPersonne: montants[rang] ?? 0 })) };
    });
  }

  /** Une autre personne enregistre l'imputation entre la lecture et l'écriture (essai du conflit). */
  modifierImputationParAutrui(): void {
    this.imputation = { ...this.imputation, categorie: "ENGAGEMENT", version: this.imputation.version + 1 };
  }
}
