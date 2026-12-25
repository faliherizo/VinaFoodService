import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { MenuGateway, RetourCycle } from "../menu/application/port/MenuGateway";
import {
  VALIDATION_VIERGE, type CommentaireCellule, type Controles, type CoutPrevisionnel, type GabaritMets, type MetsClasse, type ModificationMenu, type ParametresCout,
  type PopularitesCycle,
  type ReferencesMenu, type Regle,
  type RepasCompose, type SaisieRegle, type SaisieRepas, type Strategie,
} from "../menu/domaine/modele/Composition";
import {
  estModifiable, LIGNEE_PREMIERE, type Calage, type Cycle, type CycleResume, type JourCalendrier, type JourneeThematique, type NouveauCycle, type PageListe,
  type Site,
} from "../menu/domaine/modele/Cycle";
import type { MenuDuJour } from "../menu/domaine/modele/MenuDuJour";
import type {
  DecisionAPrendre, DecisionEnregistree, DemandeRecommandations, FacteurRecommandation, Proposition, Recommandations, ReemploiIntrouvable,
} from "../menu/domaine/modele/Recommandation";
import type {
  ComparaisonScenarios, DemandeSimulation, NouveauScenario, ScenarioResume, Simulation,
} from "../menu/domaine/modele/Simulation";
import { repasDe } from "../menu/domaine/regle/composition";
import { SimulationsMemoire, type ContenuSimulations } from "./SimulationsMemoire";

const INVALIDE = "commun.validation.invalide";
const TAILLE = 10;
/** Sujet de la personne connectée dans la doublure : celle qui soumet ne peut pas décider (ADR 0120). */
export const SUJET = "moi";

/** Contenu initial de la doublure ; `panne` fait échouer la lecture des cycles, `calage` répond pour tout site et premier jour. */
export interface ContenuMenu {
  readonly sites?: readonly Site[];
  readonly journees?: readonly JourneeThematique[];
  readonly calage?: Calage;
  readonly calendrier?: readonly JourCalendrier[];
  readonly panne?: Error;
  readonly references?: ReferencesMenu;
  readonly mets?: readonly MetsClasse[];
  readonly controles?: Controles;
  /** Absent : le coût prévisionnel est refusé (404, site hors de la portée de `cout.lire`). */
  readonly cout?: CoutPrevisionnel;
  readonly modifications?: readonly ModificationMenu[];
  /** Absent : aucun repas n'a de popularité prévue. */
  readonly popularites?: PopularitesCycle;
  readonly strategies?: readonly Strategie[];
  readonly regles?: readonly Regle[];
  /** Propositions servies selon la stratégie demandée ; une proposition décidée n'est plus proposée. */
  readonly propositions?: readonly Proposition[];
  /** Surplus sans réemploi, servis avec la stratégie `reemploi-surplus`. */
  readonly introuvables?: readonly ReemploiIntrouvable[];
  readonly facteursRecommandation?: readonly FacteurRecommandation[];
  /** La lecture des recommandations échoue de cette erreur (ex. 422 `menu.recommandation.trop-vaste`). */
  readonly panneRecommandations?: Error;
  readonly decisions?: readonly DecisionEnregistree[];
  /** Simulation de scénarios (VF-20). */
  readonly simulations?: ContenuSimulations;
  /** Menu du jour servi pour le site et le jour demandés (VF-42) ; absent : aucun site consultable. */
  readonly menuDuJour?: (siteId: string, jour: string) => MenuDuJour;
  /** Gabarits des mets à composantes substituables (VF-89) ; absent : aucun. */
  readonly gabarits?: readonly GabaritMets[];
  /** Stratégie du coût par convive (VF-89) ; absent : parts égales, jamais fixée. */
  readonly parametresCout?: ParametresCout;
}

/** Stratégies du coût par convive offertes côté serveur (VF-89). */
export const STRATEGIES_COUT_CONVIVE = ["parts-egales", "popularite-observee"] as const;

/** Menu du jour d'un résident sans site consultable. */
export const MENU_DU_JOUR_SANS_SITE: MenuDuJour = { site: null, sites: [], jour: null, aujourdhui: null, precedent: null, suivant: null,
  publie: false, repas: [] };

/** Stratégies du registre côté serveur (VF-19). */
export const STRATEGIES_RECOMMANDATION = ["ingredients-communs", "mets-apprecies", "reemploi-surplus"] as const;

/** Version lue dépassée : 409 qui nomme l'auteur de la version courante (ADR 0040). */
function verifierVersion(courante: number, lue: number): void {
  if (courante !== lue) {
    throw new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Camille Roy", modifieLe: "2026-12-04T15:30:00Z" });
  }
}

/** Mets recommandés que la saisie écarte (VF-90) ; les écarter sans motif est refusé comme par l'API. */
function ecartesExigeantUnMotif(precedent: RepasCompose | undefined, saisie: SaisieRepas): readonly string[] {
  const ecartes = (precedent?.recommandes ?? []).filter((recetteId) => !saisie.choix.includes(recetteId));
  if (ecartes.length > 0 && saisie.motif.trim() === "") {
    throw new ErreurApi(400, INVALIDE, [{ champ: "motif", code: "menu.repas.motif-requis" }]);
  }
  return ecartes;
}

function regleDe(saisie: SaisieRegle): Omit<Regle, "id" | "version"> {
  return { strategie: saisie.strategie, severite: saisie.severite, estActive: saisie.estActive,
    typeSiteId: saisie.typeSiteId === "" ? null : saisie.typeSiteId,
    parametres: { familles: saisie.familles, accords: saisie.accords, seuil: saisie.seuil.trim() === "" ? null : Number(saisie.seuil),
      typesRepas: saisie.typesRepas, typesPlat: saisie.typesPlat } };
}

/**
 * Doublure en mémoire : mêmes refus que l'API (400 par champ, calage, cycle non modifiable 409, cycle inconnu 404, version dépassée
 * 409, transition interdite, cycle vide ou non conforme, décision par l'auteur de la soumission).
 */
export class MenuMemoire implements MenuGateway {
  private readonly cycles: Cycle[];
  private readonly mets: MetsClasse[];
  private readonly regles: Regle[];
  private readonly modifications: ModificationMenu[];
  /** Décisions enregistrées, de la plus récente à la plus ancienne. */
  readonly decisions: DecisionEnregistree[];
  /** Décisions reçues, telles qu'envoyées par l'écran. */
  readonly decisionsRecues: DecisionAPrendre[] = [];
  private compteur = 0;
  /** Stratégie courante du coût par convive (VF-89). */
  parametresCout: ParametresCout;
  /** Mets demandés aux variantes, dans l'ordre (VF-89). */
  readonly demandesVariantes: (readonly string[])[] = [];
  /** Périodes demandées au calendrier, dans l'ordre. */
  readonly periodes: { du: string; au: string }[] = [];
  /** Sites et jours demandés au menu du jour, dans l'ordre (VF-42). */
  readonly demandesMenuDuJour: { siteId: string; jour: string }[] = [];
  /** Simulation de scénarios sur les cycles de cette doublure (VF-20). */
  readonly simulations: SimulationsMemoire;

  constructor(cycles: readonly Cycle[] = [], private readonly contenu: ContenuMenu = {}) {
    this.cycles = [...cycles];
    this.mets = [...(contenu.mets ?? [])];
    this.regles = [...(contenu.regles ?? [])];
    this.modifications = [...(contenu.modifications ?? [])];
    this.decisions = [...(contenu.decisions ?? [])];
    this.parametresCout = contenu.parametresCout ?? { strategie: "parts-egales", version: 0, appliquee: "parts-egales",
      strategies: [...STRATEGIES_COUT_CONVIVE] };
    this.simulations = new SimulationsMemoire({ trouver: (id) => this.trouver(id), remplacer: (cycle) => this.remplacer(cycle) },
      contenu.simulations);
  }

  lireMenuDuJour(siteId: string, jour: string): Promise<MenuDuJour> {
    this.demandesMenuDuJour.push({ siteId, jour });
    return this.executer(() => this.contenu.menuDuJour?.(siteId, jour) ?? MENU_DU_JOUR_SANS_SITE);
  }

  /** Cycle tel qu'enregistré dans la doublure (après les écritures). */
  cycle(id: string): Cycle | undefined {
    return this.cycles.find((candidat) => candidat.id === id);
  }

  listerSites(): Promise<readonly Site[]> {
    return Promise.resolve([...(this.contenu.sites ?? [])]);
  }

  listerJourneesThematiques(): Promise<readonly JourneeThematique[]> {
    return Promise.resolve([...(this.contenu.journees ?? [])]);
  }

  lireCalage(): Promise<Calage> {
    return Promise.resolve(this.contenu.calage ?? { sejourLePlusLong: null, dureeProposee: null, rotations: [] });
  }

  listerCycles(siteId: string, page: number): Promise<PageListe<CycleResume>> {
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    const retenus = this.cycles.filter((cycle) => siteId === "" || cycle.siteId === siteId).sort((a, b) => b.debut.localeCompare(a.debut));
    return Promise.resolve({ elements: retenus.slice((page - 1) * TAILLE, page * TAILLE), page,
      totalPages: Math.max(1, Math.ceil(retenus.length / TAILLE)) });
  }

  creerCycle(nouveau: NouveauCycle): Promise<string> {
    return this.executer(() => {
      this.valider(nouveau);
      const id = this.nouvelId();
      this.cycles.push({ id, siteId: nouveau.siteId, nom: nouveau.nom.trim(), dureeJours: Number(nouveau.dureeJours), debut: nouveau.debut,
        etat: "BROUILLON", exceptions: [], version: 0, repas: [], validation: VALIDATION_VIERGE, lignee: LIGNEE_PREMIERE });
      return id;
    });
  }

  lireCycle(id: string): Promise<Cycle> {
    return this.executer(() => this.trouver(id));
  }

  prevoirException(id: string, exception: { readonly jour: string; readonly journeeThematiqueId: string }): Promise<void> {
    return this.executer(() => {
      const cycle = this.modifiable(id);
      const jour = Number(exception.jour);
      const erreurs = [
        ...(Number.isInteger(jour) && jour >= 1 && jour <= cycle.dureeJours ? [] : [{ champ: "jour", code: "menu.exception.jour-hors-cycle" }]),
        ...((this.contenu.journees ?? []).some((journee) => journee.id === exception.journeeThematiqueId && journee.estEnVigueur)
          ? [] : [{ champ: "journeeThematiqueId", code: "menu.exception.journee-inconnue" }]),
      ];
      if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
      this.remplacer({ ...cycle, exceptions: [...cycle.exceptions.filter((autre) => autre.jour !== jour),
        { jour, journeeThematiqueId: exception.journeeThematiqueId }] });
    });
  }

  retirerException(id: string, jour: number): Promise<void> {
    return this.executer(() => {
      const cycle = this.modifiable(id);
      this.remplacer({ ...cycle, exceptions: cycle.exceptions.filter((exception) => exception.jour !== jour) });
    });
  }

  lireCalendrier(id: string, du: string, au: string): Promise<readonly JourCalendrier[]> {
    return this.executer(() => {
      this.trouver(id);
      this.periodes.push({ du, au });
      return [...(this.contenu.calendrier ?? [])];
    });
  }

  lireReferences(): Promise<ReferencesMenu> {
    return Promise.resolve(this.contenu.references ?? { typesSite: [], typesRepas: [], familles: [], typesPlat: [] });
  }

  listerMets(typePlatId: string, page: number): Promise<PageListe<MetsClasse>> {
    const retenus = this.mets.filter((mets) => typePlatId === "" || mets.typePlatId === typePlatId);
    return Promise.resolve({ elements: retenus.slice((page - 1) * TAILLE, page * TAILLE), page,
      totalPages: Math.max(1, Math.ceil(retenus.length / TAILLE)) });
  }

  composerRepas(id: string, saisie: SaisieRepas, version: number): Promise<void> {
    return this.executer(() => {
      const cycle = this.modifiable(id);
      verifierVersion(cycle.version, version);
      this.validerChoix(saisie.choix);
      const precedent = repasDe(cycle.repas, saisie.jour, saisie.typeRepasId);
      const avant = precedent?.choix.map((mets) => mets.id) ?? [];
      const autres = cycle.repas.filter((repas) => repas.jour !== saisie.jour || repas.typeRepasId !== saisie.typeRepasId);
      const choix = saisie.choix.map((idMets) => ({ id: idMets, nom: this.nomDuMets(idMets), typePlatId: null, estActif: true }));
      const variantes = choix.length === 0 ? [] : [...saisie.variantes];
      const ecartes = ecartesExigeantUnMotif(precedent, saisie);
      const recommandes = (precedent?.recommandes ?? []).filter((recetteId) => saisie.choix.includes(recetteId));
      this.remplacer({ ...cycle, version: cycle.version + 1,
        repas: choix.length === 0 ? autres : [...autres, { jour: saisie.jour, typeRepasId: saisie.typeRepasId, choix, variantes, recommandes }] });
      this.modifications.unshift({ jour: saisie.jour, typeRepasId: saisie.typeRepasId, avant, apres: [...saisie.choix],
        variantesAvant: precedent?.variantes ?? [], variantesApres: variantes, recommandesEcartes: ecartes,
        motif: saisie.motif.trim() === "" ? null : saisie.motif.trim(), auteur: SUJET, auteurNom: null, le: "2026-12-05T14:00:00Z" });
    });
  }

  soumettreCycle(id: string, version: number): Promise<void> {
    return this.executer(() => {
      const cycle = this.trouver(id);
      verifierVersion(cycle.version, version);
      if (!estModifiable(cycle)) throw new ErreurApi(409, "menu.cycle.transition-invalide");
      if (cycle.repas.length === 0) throw new ErreurApi(409, "menu.cycle.vide");
      if (this.contenu.controles?.estBloquant === true) throw new ErreurApi(409, "menu.cycle.non-conforme");
      this.remplacer({ ...cycle, etat: "EN_VALIDATION", version: cycle.version + 1,
        validation: { ...VALIDATION_VIERGE, soumisPar: SUJET, soumisLe: "2026-12-05T14:00:00Z" } });
    });
  }

  approuverCycle(id: string, version: number): Promise<void> {
    return this.executer(() => this.decider(id, version, null));
  }

  retournerCycle(id: string, retour: RetourCycle, version: number): Promise<void> {
    return this.executer(() => {
      const commentaire = retour.commentaire.trim();
      if ((commentaire === "" && retour.cellules.length === 0) || commentaire.length > 2000) {
        throw new ErreurApi(400, INVALIDE, [{ champ: "commentaire", code: "menu.cycle.commentaire-invalide" }]);
      }
      const erreurs = retour.cellules.flatMap((cellule, rang) => [
        ...(cellule.jour >= 1 && cellule.jour <= this.trouver(id).dureeJours ? [] : [{ champ: `commentaires[${String(rang)}].jour`,
          code: "menu.retour.cellule-hors-cycle" }]),
        ...(cellule.commentaire.trim() === "" ? [{ champ: `commentaires[${String(rang)}].commentaire`, code: "menu.cycle.commentaire-invalide" }]
          : []),
      ]);
      if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
      this.decider(id, version, commentaire === "" ? null : commentaire, retour.cellules);
    });
  }

  creerNouvelleVersion(id: string): Promise<string> {
    return this.executer(() => {
      const cycle = this.trouver(id);
      if (cycle.etat !== "APPROUVE") throw new ErreurApi(409, "menu.cycle.transition-invalide");
      if (cycle.lignee.suivanteId !== null) throw new ErreurApi(409, "menu.cycle.nouvelle-version-existante");
      const nouvelle = this.nouvelId();
      this.remplacer({ ...cycle, lignee: { ...cycle.lignee, suivanteId: nouvelle } });
      this.cycles.push({ ...cycle, id: nouvelle, etat: "BROUILLON", version: 0, validation: VALIDATION_VIERGE,
        lignee: { numero: cycle.lignee.numero + 1, precedenteId: cycle.id, creeePar: SUJET, creeeParNom: null, creeeLe: "2026-12-06T14:00:00Z",
          suivanteId: null } });
      return nouvelle;
    });
  }

  lireControles(id: string): Promise<Controles> {
    return this.executer(() => {
      const cycle = this.trouver(id);
      return { ...(this.contenu.controles ?? { date: "2026-12-05", estBloquant: false, regles: [] }),
        reglesFigeesLe: cycle.validation.reglesFigeesLe };
    });
  }

  lireCoutPrevisionnel(id: string): Promise<CoutPrevisionnel> {
    return this.executer(() => {
      this.trouver(id);
      if (this.contenu.cout === undefined) throw new ErreurApi(404, "menu.cycle.introuvable");
      return this.contenu.cout;
    });
  }

  lirePopularites(id: string): Promise<PopularitesCycle> {
    return this.executer(() => {
      this.trouver(id);
      return this.contenu.popularites ?? { date: "2026-12-05", repas: [] };
    });
  }

  listerModifications(id: string, page: number): Promise<PageListe<ModificationMenu>> {
    return this.executer(() => {
      this.trouver(id);
      return { elements: this.modifications.slice((page - 1) * TAILLE, page * TAILLE), page,
        totalPages: Math.max(1, Math.ceil(this.modifications.length / TAILLE)) };
    });
  }

  lireVariantesMets(recettes: readonly string[]): Promise<readonly GabaritMets[]> {
    this.demandesVariantes.push([...recettes]);
    return Promise.resolve((this.contenu.gabarits ?? []).filter((gabarit) => recettes.includes(gabarit.recetteId)));
  }

  lireParametresCout(): Promise<ParametresCout> {
    return Promise.resolve(this.parametresCout);
  }

  remplacerParametresCout(strategie: string, version: number): Promise<void> {
    return this.executer(() => {
      verifierVersion(this.parametresCout.version, version);
      if (!this.parametresCout.strategies.includes(strategie)) {
        throw new ErreurApi(400, INVALIDE, [{ champ: "strategie", code: "menu.parametres-cout.strategie-inconnue" }]);
      }
      this.parametresCout = { ...this.parametresCout, strategie, appliquee: strategie, version: this.parametresCout.version + 1 };
    });
  }

  listerStrategies(): Promise<readonly Strategie[]> {
    return Promise.resolve([...(this.contenu.strategies ?? [])]);
  }

  listerRegles(): Promise<readonly Regle[]> {
    return Promise.resolve([...this.regles]);
  }

  creerRegle(saisie: SaisieRegle): Promise<string> {
    return this.executer(() => {
      this.validerRegle(saisie);
      const id = this.nouvelId();
      this.regles.push({ id, ...regleDe(saisie), version: 0 });
      return id;
    });
  }

  modifierRegle(id: string, saisie: SaisieRegle, version: number): Promise<void> {
    return this.executer(() => {
      const rang = this.regles.findIndex((regle) => regle.id === id);
      const regle = this.regles[rang];
      if (regle === undefined) throw new ErreurApi(404, "menu.regle.introuvable");
      verifierVersion(regle.version, version);
      this.validerRegle(saisie);
      this.regles[rang] = { id, ...regleDe(saisie), version: regle.version + 1 };
    });
  }

  classerMets(recetteId: string, familles: readonly string[], version: number): Promise<void> {
    return this.executer(() => {
      const rang = this.mets.findIndex((mets) => mets.id === recetteId);
      const mets = this.mets[rang];
      if (mets === undefined) throw new ErreurApi(404, "menu.mets.introuvable");
      verifierVersion(mets.version, version);
      if (familles.length > 5) throw new ErreurApi(400, INVALIDE, [{ champ: "familles", code: "menu.mets.familles-trop-nombreuses" }]);
      this.mets[rang] = { ...mets, familles: [...familles], version: mets.version + 1 };
    });
  }

  lireRecommandations(demande: DemandeRecommandations): Promise<Recommandations> {
    return this.executer(() => {
      const cycle = this.trouver(demande.cycleId);
      if (this.contenu.panneRecommandations !== undefined) throw this.contenu.panneRecommandations;
      this.validerDemande(demande);
      return { cycleId: cycle.id, version: cycle.version, etat: cycle.etat, modifiable: estModifiable(cycle), strategie: demande.strategie,
        strategies: [...STRATEGIES_RECOMMANDATION], du: demande.date === "" ? "2026-12-06" : demande.date, au: "2026-12-19",
        propositions: this.propositionsOuvertes(demande.strategie),
        introuvables: demande.strategie === "reemploi-surplus" ? [...(this.contenu.introuvables ?? [])] : [],
        facteurs: [...(this.contenu.facteursRecommandation ?? [])] };
    });
  }

  deciderRecommandation(id: string, decision: DecisionAPrendre): Promise<number> {
    return this.executer(() => {
      const cycle = this.trouver(id);
      verifierVersion(cycle.version, decision.version);
      this.decisionsRecues.push(decision);
      const motif = decision.motif?.trim() ?? "";
      if (decision.decision === "REFUSEE" && (motif === "" || motif.length > 500)) {
        throw new ErreurApi(400, INVALIDE, [{ champ: "motif", code: "menu.recommandation.motif-requis" }]);
      }
      const proposition = this.propositionsOuvertes(decision.demande.strategie).find((candidate) => candidate.cle === decision.cle);
      if (proposition === undefined) throw new ErreurApi(409, "menu.recommandation.perimee");
      const modifie = decision.decision === "ACCEPTEE" && !proposition.datee;
      if (modifie) this.appliquer(this.modifiable(id), proposition);
      this.tracer(proposition, decision, cycle.version);
      return modifie ? cycle.version + 1 : cycle.version;
    });
  }

  listerDecisions(id: string, page: number): Promise<PageListe<DecisionEnregistree>> {
    return this.executer(() => {
      this.trouver(id);
      return { elements: this.decisions.slice((page - 1) * TAILLE, page * TAILLE), page,
        totalPages: Math.max(1, Math.ceil(this.decisions.length / TAILLE)) };
    });
  }

  simuler(demande: DemandeSimulation): Promise<Simulation> {
    return this.simulations.simuler(demande);
  }

  enregistrerScenario(nouveau: NouveauScenario): Promise<string> {
    return this.simulations.enregistrerScenario(nouveau);
  }

  listerScenarios(cycle: string, page: number): Promise<PageListe<ScenarioResume>> {
    return this.simulations.listerScenarios(cycle, page);
  }

  lireScenario(cycle: string, scenario: string): Promise<Simulation> {
    return this.simulations.lireScenario(cycle, scenario);
  }

  comparerScenarios(cycle: string, scenarios: readonly string[]): Promise<ComparaisonScenarios> {
    return this.simulations.comparerScenarios(cycle, scenarios);
  }

  appliquerScenario(cycle: string, scenario: string, version: number): Promise<number> {
    return this.simulations.appliquerScenario(cycle, scenario, version);
  }

  private validerDemande(demande: DemandeRecommandations): void {
    const horizon = Number(demande.horizonJours);
    const erreurs = [
      ...((STRATEGIES_RECOMMANDATION as readonly string[]).includes(demande.strategie) ? []
        : [{ champ: "strategie", code: "menu.recommandation.strategie-inconnue" }]),
      ...(demande.horizonJours === "" || (Number.isInteger(horizon) && horizon >= 1 && horizon <= 28) ? []
        : [{ champ: "horizonJours", code: "menu.recommandation.horizon-invalide" }]),
    ];
    if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
  }

  /** Propositions de la stratégie qui n'ont pas encore été décidées. */
  private propositionsOuvertes(strategie: string): Proposition[] {
    return (this.contenu.propositions ?? []).filter((proposition) => proposition.strategie === strategie
      && !this.decisions.some((decision) => decision.id === `decision-${proposition.cle}`));
  }

  /** Remplace le mets dans le repas visé (ou l'ajoute), version suivante. */
  private appliquer(cycle: Cycle, proposition: Proposition): void {
    const repas = repasDe(cycle.repas, proposition.jour, proposition.typeRepasId);
    const autres = cycle.repas.filter((candidat) => candidat !== repas);
    const conserves = (repas?.choix ?? []).filter((mets) => mets.id !== proposition.remplace?.recetteId);
    this.remplacer({ ...cycle, version: cycle.version + 1, repas: [...autres, { jour: proposition.jour, typeRepasId: proposition.typeRepasId,
      variantes: (repas?.variantes ?? []).filter((variante) => variante.recetteId !== proposition.remplace?.recetteId),
      recommandes: [...(repas?.recommandes ?? []).filter((id) => conserves.some((mets) => mets.id === id)), proposition.propose.recetteId], choix: [...conserves, { id: proposition.propose.recetteId, nom: proposition.propose.nom, typePlatId: null, estActif: true }] }] });
  }

  private tracer(proposition: Proposition, decision: DecisionAPrendre, version: number): void {
    this.decisions.unshift({ id: `decision-${proposition.cle}`, strategie: proposition.strategie, decision: decision.decision,
      jour: proposition.jour, typeRepasId: proposition.typeRepasId, date: proposition.date, remplaceId: proposition.remplace?.recetteId ?? null,
      remplaceNom: proposition.remplace?.nom ?? null, proposeId: proposition.propose.recetteId, proposeNom: proposition.propose.nom, surplusId: proposition.surplusId,
      motif: decision.decision === "REFUSEE" ? (decision.motif?.trim() ?? null) : null, facteurs: proposition.facteurs, versionCycle: version,
      decidePar: SUJET, decideLe: "2026-12-06T14:00:00Z" });
  }

  /** Approbation (`cellules` absentes) ou retour ; l'approbation fige les règles et remplace la version précédente approuvée (VF-90). */
  private decider(id: string, version: number, commentaire: string | null, cellules?: readonly CommentaireCellule[]): void {
    const cycle = this.trouver(id);
    verifierVersion(cycle.version, version);
    if (cycle.etat !== "EN_VALIDATION") throw new ErreurApi(409, "menu.cycle.transition-invalide");
    if (cycle.validation.soumisPar === SUJET) throw new ErreurApi(409, "menu.cycle.validation-par-l-auteur");
    const approuve = cellules === undefined;
    this.remplacer({ ...cycle, etat: approuve ? "APPROUVE" : "RETOURNE", version: cycle.version + 1,
      validation: { ...cycle.validation, decidePar: SUJET, decideLe: "2026-12-05T15:00:00Z", commentaire, commentaires: cellules ?? [],
        reglesFigeesLe: approuve ? "2026-12-05T15:00:00Z" : null } });
    const precedente = cycle.lignee.precedenteId === null ? undefined : this.cycle(cycle.lignee.precedenteId);
    if (approuve && precedente?.etat === "APPROUVE") this.remplacer({ ...precedente, etat: "REMPLACE", version: precedente.version + 1 });
  }

  private validerChoix(choix: readonly string[]): void {
    const erreurs = [
      ...(choix.length > 8 ? [{ champ: "choix", code: "menu.repas.choix-trop-nombreux" }] : []),
      ...choix.flatMap((idMets, rang) => (this.mets.some((mets) => mets.id === idMets) ? []
        : [{ champ: `choix[${String(rang)}]`, code: "menu.repas.mets-inconnu" }])),
    ];
    if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
  }

  /** Stratégie offerte, paramètres exigés renseignés, seuil dans ses bornes (CA-5). */
  private validerRegle(saisie: SaisieRegle): void {
    const strategie = (this.contenu.strategies ?? []).find((offerte) => offerte.code === saisie.strategie);
    if (strategie === undefined) throw new ErreurApi(400, INVALIDE, [{ champ: "strategie", code: "menu.regle.strategie-inconnue" }]);
    const seuil = saisie.seuil.trim() === "" ? null : Number(saisie.seuil);
    const renseigne: Readonly<Record<Strategie["parametres"][number], boolean>> = { FAMILLES: saisie.familles.length > 0,
      ACCORDS: saisie.accords.length > 0, SEUIL: seuil !== null, TYPES_REPAS: saisie.typesRepas.length > 0, TYPES_PLAT: saisie.typesPlat.length > 0 };
    const champs: Readonly<Record<Strategie["parametres"][number], string>> = { FAMILLES: "parametres.familles", ACCORDS: "parametres.accords",
      SEUIL: "parametres.seuil", TYPES_REPAS: "parametres.typesRepas", TYPES_PLAT: "parametres.typesPlat" };
    const horsBornes = seuil !== null && (seuil < (strategie.seuilMinimum ?? seuil) || seuil > (strategie.seuilMaximum ?? seuil));
    const erreurs = [
      ...strategie.parametresExiges.filter((parametre) => !renseigne[parametre])
        .map((parametre) => ({ champ: champs[parametre], code: "menu.regle.parametre-requis" })),
      ...(horsBornes ? [{ champ: "parametres.seuil", code: "menu.regle.seuil-invalide" }] : []),
    ];
    if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
  }

  private nomDuMets(id: string): string | null {
    return this.mets.find((mets) => mets.id === id)?.nom ?? null;
  }

  private valider(nouveau: NouveauCycle): void {
    const erreurs = [
      ...((this.contenu.sites ?? []).some((site) => site.id === nouveau.siteId && site.estActif) ? [] : [{ champ: "siteId", code: "menu.cycle.site-inconnu" }]),
      ...(nouveau.nom.trim().length >= 2 ? [] : [{ champ: "nom", code: "menu.cycle.nom-invalide" }]),
      ...(nouveau.debut === "" ? [{ champ: "debut", code: "menu.cycle.debut-requis" }] : []),
      ...this.erreursDuree(nouveau.dureeJours),
    ];
    if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
  }

  /** Durée entière de 1 à 120 jours, qui couvre le séjour le plus long du calage (s'il y en a un). */
  private erreursDuree(saisie: string): readonly { champ: string; code: string }[] {
    const duree = Number(saisie);
    if (saisie.trim() === "" || !Number.isInteger(duree) || duree < 1 || duree > 120) return [{ champ: "dureeJours", code: "menu.cycle.duree-invalide" }];
    const sejour = this.contenu.calage?.sejourLePlusLong ?? null;
    return sejour !== null && duree < sejour ? [{ champ: "dureeJours", code: "menu.cycle.duree-inferieure-au-sejour" }] : [];
  }

  private modifiable(id: string): Cycle {
    const cycle = this.trouver(id);
    if (!estModifiable(cycle)) throw new ErreurApi(409, "menu.cycle.non-modifiable");
    return cycle;
  }

  private trouver(id: string): Cycle {
    const cycle = this.cycles.find((candidat) => candidat.id === id);
    if (cycle === undefined) throw new ErreurApi(404, "menu.cycle.introuvable");
    return cycle;
  }

  private remplacer(cycle: Cycle): void {
    this.cycles[this.cycles.findIndex((candidat) => candidat.id === cycle.id)] = cycle;
  }

  private nouvelId(): string {
    this.compteur += 1;
    return `id-${String(this.compteur)}`;
  }

  private executer<T>(action: () => T): Promise<T> {
    try {
      return Promise.resolve(action());
    } catch (erreur) {
      return Promise.reject(erreur instanceof Error ? erreur : new Error(String(erreur)));
    }
  }
}
