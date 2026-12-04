import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { PrevisionGateway } from "../prevision/application/port/PrevisionGateway";
import type { Contingent, NouveauContingent, NouvelleCedule, Site } from "../prevision/domaine/modele/Contingent";

const INVALIDE = "commun.validation.invalide";

function entier(saisie: string, minimum: number, maximum: number): boolean {
  const valeur = Number(saisie);
  return saisie.trim() !== "" && Number.isInteger(valeur) && valeur >= minimum && valeur <= maximum;
}

/** Doublure en mémoire : mêmes refus que l'API (400 par champ, nom ou cédule en double 409, contingent inconnu 404). */
export class PrevisionMemoire implements PrevisionGateway {
  private readonly contingents: Contingent[];
  private compteur = 0;

  /** `panne` : la lecture des contingents échoue. */
  constructor(contingents: readonly Contingent[] = [], private readonly sites: readonly Site[] = [], private readonly panne?: Error) {
    this.contingents = [...contingents];
  }

  listerContingents(): Promise<readonly Contingent[]> {
    if (this.panne !== undefined) return Promise.reject(this.panne);
    return Promise.resolve([...this.contingents].sort((a, b) => a.nom.localeCompare(b.nom)));
  }

  listerSites(): Promise<readonly Site[]> {
    return Promise.resolve([...this.sites]);
  }

  creerContingent(nouveau: NouveauContingent): Promise<string> {
    return this.executer(() => {
      const erreurs = [
        ...(nouveau.nom.trim().length >= 2 ? [] : [{ champ: "nom", code: "prevision.contingent.nom-invalide" }]),
        ...(entier(nouveau.effectif, 1, 100_000) ? [] : [{ champ: "effectif", code: "prevision.contingent.effectif-invalide" }]),
      ];
      if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
      if (this.contingents.some((contingent) => contingent.nom === nouveau.nom.trim())) {
        throw new ErreurApi(409, "prevision.contingent.nom-deja-utilise");
      }
      const id = this.nouvelId();
      this.contingents.push({ id, nom: nouveau.nom.trim(), effectif: Number(nouveau.effectif), cedules: [] });
      return id;
    });
  }

  ajouterCedule(contingent: string, nouvelle: NouvelleCedule): Promise<string> {
    return this.executer(() => {
      const rang = this.contingents.findIndex((candidat) => candidat.id === contingent);
      const trouve = this.contingents[rang];
      if (trouve === undefined) throw new ErreurApi(404, "prevision.contingent.introuvable");
      this.valider(nouvelle);
      const id = this.nouvelId();
      this.contingents[rang] = { ...trouve, cedules: [...trouve.cedules, { id, siteId: nouvelle.siteId, joursPresents: Number(nouvelle.joursPresents),
        joursAbsents: Number(nouvelle.joursAbsents), premiereArrivee: nouvelle.premiereArrivee }] };
      return id;
    });
  }

  private valider(nouvelle: NouvelleCedule): void {
    const erreurs = [
      ...(this.sites.some((site) => site.id === nouvelle.siteId && site.estActif) ? [] : [{ champ: "siteId", code: "prevision.cedule.site-inconnu" }]),
      ...(entier(nouvelle.joursPresents, 1, 60) ? [] : [{ champ: "joursPresents", code: "prevision.cedule.jours-presents-invalides" }]),
      ...(entier(nouvelle.joursAbsents, 0, 60) ? [] : [{ champ: "joursAbsents", code: "prevision.cedule.jours-absents-invalides" }]),
      ...(nouvelle.premiereArrivee === "" ? [{ champ: "premiereArrivee", code: "prevision.cedule.premiere-arrivee-requise" }] : []),
    ];
    if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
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
