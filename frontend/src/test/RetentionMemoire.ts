import type { RetentionGateway } from "../retention/application/port/RetentionGateway";
import type {
  CategorieRetention, ContenuArchive, Disposition, DocumentArchive, DureesRetention, PageListe, PagePurges, PurgeConsignee,
} from "../retention/domaine/modele/Retention";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";

const CATEGORIES: readonly CategorieRetention[] = [
  { nom: "TRACES_MESSAGES", famille: "ADMINISTRATIVE", estProtegee: false, minimum: 30, maximum: 3650 },
  { nom: "QUARANTAINE_MESSAGES", famille: "ADMINISTRATIVE", estProtegee: false, minimum: 30, maximum: 3650 },
  { nom: "NOTIFICATIONS", famille: "ADMINISTRATIVE", estProtegee: false, minimum: 30, maximum: 3650 },
  { nom: "CONSULTATIONS_SENSIBLES", famille: "AUDIT", estProtegee: false, minimum: 365, maximum: 3650 },
  { nom: "JOURNAL_ACCES", famille: "AUDIT", estProtegee: false, minimum: 365, maximum: 3650 },
  { nom: "SEJOURS_CLOS", famille: "CLINIQUE", estProtegee: true, minimum: 365, maximum: 36_500 },
  { nom: "INTERVENTIONS", famille: "CLINIQUE", estProtegee: true, minimum: 365, maximum: 36_500 }];
const REFUS = new ErreurApi(403, "commun.securite.acces-refuse", []);

/** Une page de la liste, comme l'API (20 par page). */
function page<T>(elements: readonly T[], numero: number): PageListe<T> {
  return { elements: elements.slice((numero - 1) * 20, numero * 20), page: numero, totalPages: Math.ceil(elements.length / 20),
    total: elements.length };
}

/** Première durée hors bornes (ou NaN) : elle diffère de sa valeur ramenée dans les bornes. */
function horsBornes(jours: Readonly<Record<string, number>>, prefixe: string, bornes: (categorie: CategorieRetention) => [number, number]):
  ErreurApi | null {
  const fautive = CATEGORIES.filter((categorie) => categorie.nom in jours).find((categorie) => {
    const valeur = Number(jours[categorie.nom]);
    const [minimum, maximum] = bornes(categorie);
    return Math.min(Math.max(valeur, minimum), maximum) !== valeur;
  });
  return fautive === undefined ? null : new ErreurApi(400, "commun.validation.invalide", [{ champ: `${prefixe}.${fautive.nom}`,
    code: "retention.duree-hors-bornes" }]);
}

/**
 * Doublure de la conservation : durées, registre, dispositions et archive fixés par le test, mêmes refus que l'API. La personne
 * connectée est `sujet` ; une approbation par le demandeur est refusée.
 */
export class RetentionMemoire implements RetentionGateway {
  durees: Record<string, number> = {};
  archivages: Record<string, number> = {};
  purges: PurgeConsignee[] = [];
  dispositions: Disposition[] = [];
  archives: ContenuArchive[] = [];
  sujet = "archiviste-1";
  /** Simule un échec de lecture des seules dispositions. */
  dispositionsRefusees = false;
  /** Simule un utilisateur sans la permission retention.administrer. */
  estRefuse = false;

  lireDurees(): Promise<DureesRetention> {
    if (this.estRefuse) return Promise.reject(REFUS);
    return Promise.resolve({ durees: { ...this.durees }, archivages: { ...this.archivages }, categories: CATEGORIES,
      archivageMinimum: 30, archivageMaximum: 36_500 });
  }

  definirDurees(durees: Readonly<Record<string, number>>, archivages: Readonly<Record<string, number>>): Promise<void> {
    const erreur = horsBornes(durees, "durees", (categorie) => [categorie.minimum, categorie.maximum])
      ?? horsBornes(archivages, "archivages", () => [30, 36_500]);
    if (erreur !== null) return Promise.reject(erreur);
    this.durees = { ...durees };
    this.archivages = { ...archivages };
    return Promise.resolve();
  }

  listerPurges(numero: number): Promise<PagePurges> {
    if (this.estRefuse) return Promise.reject(REFUS);
    return Promise.resolve(page(this.purges, numero));
  }

  listerDispositions(numero: number): Promise<PageListe<Disposition>> {
    if (this.dispositionsRefusees) return Promise.reject(REFUS);
    return Promise.resolve(page(this.dispositions, numero));
  }

  demanderDisposition(categorie: string): Promise<string> {
    const id = `dis-${String(this.dispositions.length + 1)}`;
    this.dispositions = [{ id, categorie, famille: "CLINIQUE", demandeePar: this.sujet, demandeeLe: "2026-11-20T10:00:00Z",
      approuveePar: null, approuveeLe: null, volume: null }, ...this.dispositions];
    return Promise.resolve(id);
  }

  approuverDisposition(disposition: string): Promise<number> {
    const cible = this.dispositions.find((candidate) => candidate.id === disposition);
    if (cible?.demandeePar === this.sujet) {
      return Promise.reject(new ErreurApi(422, "retention.disposition.meme-personne", []));
    }
    this.dispositions = this.dispositions.map((candidate) => (candidate.id === disposition
      ? { ...candidate, approuveePar: this.sujet, approuveeLe: "2026-11-20T11:00:00Z", volume: 3 } : candidate));
    return Promise.resolve(3);
  }

  listerArchives(categorie: string, numero: number): Promise<PageListe<DocumentArchive>> {
    if (this.estRefuse) return Promise.reject(REFUS);
    return Promise.resolve(page(this.archives.map((contenu) => contenu.document)
      .filter((document) => categorie === "" || document.categorie === categorie), numero));
  }

  consulterArchive(document: string): Promise<ContenuArchive> {
    const trouve = this.archives.find((contenu) => contenu.document.id === document);
    return trouve === undefined ? Promise.reject(new ErreurApi(404, "retention.archive.introuvable", [])) : Promise.resolve(trouve);
  }
}
