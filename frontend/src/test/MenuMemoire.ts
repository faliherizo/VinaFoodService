import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { MenuGateway } from "../menu/application/port/MenuGateway";
import type {
  Calage, Cycle, CycleResume, JourCalendrier, JourneeThematique, NouveauCycle, PageListe, Site,
} from "../menu/domaine/modele/Cycle";

const INVALIDE = "commun.validation.invalide";
const TAILLE = 10;

/** Contenu initial de la doublure ; `panne` fait échouer la lecture des cycles, `calage` répond pour tout site et premier jour. */
export interface ContenuMenu {
  readonly sites?: readonly Site[];
  readonly journees?: readonly JourneeThematique[];
  readonly calage?: Calage;
  readonly calendrier?: readonly JourCalendrier[];
  readonly panne?: Error;
}

/** Doublure en mémoire : mêmes refus que l'API (400 par champ, calage, cycle non modifiable 409, cycle inconnu 404). */
export class MenuMemoire implements MenuGateway {
  private readonly cycles: Cycle[];
  private compteur = 0;
  /** Périodes demandées au calendrier, dans l'ordre. */
  readonly periodes: { du: string; au: string }[] = [];

  constructor(cycles: readonly Cycle[] = [], private readonly contenu: ContenuMenu = {}) {
    this.cycles = [...cycles];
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
        etat: "BROUILLON", exceptions: [] });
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
    if (cycle.etat !== "BROUILLON") throw new ErreurApi(409, "menu.cycle.non-modifiable");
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
