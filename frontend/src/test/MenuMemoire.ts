import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { MenuGateway } from "../menu/application/port/MenuGateway";
import {
  VALIDATION_VIERGE, type Controles, type CoutPrevisionnel, type MetsClasse, type ModificationMenu, type PopularitesCycle,
  type ReferencesMenu, type Regle,
  type SaisieRegle, type SaisieRepas, type Strategie,
} from "../menu/domaine/modele/Composition";
import {
  estModifiable, type Calage, type Cycle, type CycleResume, type JourCalendrier, type JourneeThematique, type NouveauCycle, type PageListe,
  type Site,
} from "../menu/domaine/modele/Cycle";
import { repasDe } from "../menu/domaine/regle/composition";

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
}

/** Version lue dépassée : 409 qui nomme l'auteur de la version courante (ADR 0040). */
function verifierVersion(courante: number, lue: number): void {
  if (courante !== lue) {
    throw new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Camille Roy", modifieLe: "2026-12-04T15:30:00Z" });
  }
}

function regleDe(saisie: SaisieRegle): Omit<Regle, "id" | "version"> {
  return { strategie: saisie.strategie, severite: saisie.severite, estActive: saisie.estActive,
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
  private compteur = 0;
  /** Périodes demandées au calendrier, dans l'ordre. */
  readonly periodes: { du: string; au: string }[] = [];

  constructor(cycles: readonly Cycle[] = [], private readonly contenu: ContenuMenu = {}) {
    this.cycles = [...cycles];
    this.mets = [...(contenu.mets ?? [])];
    this.regles = [...(contenu.regles ?? [])];
    this.modifications = [...(contenu.modifications ?? [])];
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
        etat: "BROUILLON", exceptions: [], version: 0, repas: [], validation: VALIDATION_VIERGE });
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
    return Promise.resolve(this.contenu.references ?? { typesRepas: [], familles: [], typesPlat: [] });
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
      const avant = repasDe(cycle.repas, saisie.jour, saisie.typeRepasId)?.choix.map((mets) => mets.id) ?? [];
      const autres = cycle.repas.filter((repas) => repas.jour !== saisie.jour || repas.typeRepasId !== saisie.typeRepasId);
      const choix = saisie.choix.map((idMets) => ({ id: idMets, nom: this.nomDuMets(idMets), typePlatId: null, estActif: true }));
      this.remplacer({ ...cycle, version: cycle.version + 1,
        repas: choix.length === 0 ? autres : [...autres, { jour: saisie.jour, typeRepasId: saisie.typeRepasId, choix }] });
      this.modifications.unshift({ jour: saisie.jour, typeRepasId: saisie.typeRepasId, avant, apres: [...saisie.choix],
        motif: saisie.motif.trim() === "" ? null : saisie.motif.trim(), auteur: SUJET, le: "2026-12-05T14:00:00Z" });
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

  retournerCycle(id: string, commentaire: string, version: number): Promise<void> {
    return this.executer(() => {
      if (commentaire.trim() === "" || commentaire.length > 2000) {
        throw new ErreurApi(400, INVALIDE, [{ champ: "commentaire", code: "menu.cycle.commentaire-invalide" }]);
      }
      this.decider(id, version, commentaire.trim());
    });
  }

  lireControles(id: string): Promise<Controles> {
    return this.executer(() => {
      this.trouver(id);
      return this.contenu.controles ?? { date: "2026-12-05", estBloquant: false, regles: [] };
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

  private decider(id: string, version: number, commentaire: string | null): void {
    const cycle = this.trouver(id);
    verifierVersion(cycle.version, version);
    if (cycle.etat !== "EN_VALIDATION") throw new ErreurApi(409, "menu.cycle.transition-invalide");
    if (cycle.validation.soumisPar === SUJET) throw new ErreurApi(409, "menu.cycle.validation-par-l-auteur");
    this.remplacer({ ...cycle, etat: commentaire === null ? "APPROUVE" : "RETOURNE", version: cycle.version + 1,
      validation: { ...cycle.validation, decidePar: SUJET, decideLe: "2026-12-05T15:00:00Z", commentaire } });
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
