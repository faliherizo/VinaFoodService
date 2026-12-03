import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { CataloguesGateway } from "../referentiel/application/port/CataloguesGateway";
import type {
  Catalogue, ChangementDisponibilite, Correspondance, LibellesSaisis, ModificationValeur, NouveauCatalogue, NouvelleCorrespondance,
  NouvelleValeur, PageDe, ValeurCatalogue,
} from "../referentiel/domaine/modele/Catalogue";

const CODE_CATALOGUE = /^[a-z0-9][a-z0-9-]{0,39}$/;
const CODE_VALEUR = /^[A-Z0-9][A-Z0-9_.-]{0,39}$/;
const AUJOURDHUI = "2026-11-10";
const TAILLE = 2;

type Erreurs = { champ: string; code: string }[];

/**
 * Doublure en mémoire : mêmes refus que l'API (400 par champ, 409, 422, 404) ; pages de deux éléments pour tester la pagination.
 * Une valeur suspendue n'est plus en vigueur, comme côté serveur (MT-04 bis). Un catalogue modifié sur une version dépassée est
 * refusé par un 409 nommant l'auteur de la version courante (EF-03) ; {@link modifierParAutrui} simule l'autre session.
 */
export class CataloguesMemoire implements CataloguesGateway {
  private readonly catalogues: Catalogue[];
  private readonly valeurs: ValeurCatalogue[];
  private readonly correspondances: Correspondance[];
  private compteur = 0;
  private readonly auteurs = new Map<string, { auteur: string; modifieLe: string }>();
  private panneRelecture: Error | undefined;

  constructor(catalogues: readonly Catalogue[] = [], valeurs: readonly ValeurCatalogue[] = [], private readonly panne?: Error,
    correspondances: readonly Correspondance[] = []) {
    this.catalogues = [...catalogues];
    this.valeurs = [...valeurs];
    this.correspondances = [...correspondances];
  }

  listerCatalogues(): Promise<readonly Catalogue[]> {
    return this.panne === undefined ? Promise.resolve([...this.catalogues]) : Promise.reject(this.panne);
  }

  creerCatalogue(nouveau: NouveauCatalogue): Promise<string> {
    return this.executer(() => {
      CataloguesMemoire.verifier([
        ...(CODE_CATALOGUE.test(nouveau.code) ? [] : [{ champ: "code", code: "referentiel.catalogue.code-invalide" }]),
        ...CataloguesMemoire.erreursLibelles(nouveau.libelles.francais),
      ]);
      if (this.catalogues.some((catalogue) => catalogue.code === nouveau.code)) {
        throw new ErreurApi(409, "referentiel.catalogue.code-deja-utilise");
      }
      const id = this.nouvelId();
      this.catalogues.push({ id, code: nouveau.code, libelles: { "fr-CA": nouveau.libelles.francais }, version: 0 });
      return id;
    });
  }

  lireCatalogue(catalogue: string): Promise<Catalogue> {
    return this.panneRelecture === undefined ? this.executer(() => this.trouver(catalogue)) : Promise.reject(this.panneRelecture);
  }

  /** La relecture de la version courante échoue désormais (ex. session expirée entre-temps). */
  echouerRelecture(erreur: Error): void {
    this.panneRelecture = erreur;
  }

  modifierCatalogue(catalogue: string, libelles: LibellesSaisis, version: number): Promise<void> {
    return this.executer(() => {
      const trouve = this.trouver(catalogue);
      CataloguesMemoire.verifier(CataloguesMemoire.erreursLibelles(libelles.francais));
      if (trouve.version !== version) {
        throw new ErreurApi(409, "commun.conflit.modification-concurrente", [],
          this.auteurs.get(catalogue) ?? { auteur: "Une autre personne", modifieLe: "2026-11-10T14:00:00Z" });
      }
      this.catalogues[this.catalogues.indexOf(trouve)] = { ...trouve, libelles: CataloguesMemoire.libelles(libelles),
        version: version + 1 };
    });
  }

  /** L'autre session enregistre une nouvelle version du catalogue (EF-03). */
  modifierParAutrui(catalogue: string, francais: string, auteur: string, modifieLe: string): void {
    const trouve = this.trouver(catalogue);
    this.catalogues[this.catalogues.indexOf(trouve)] = { ...trouve, libelles: { "fr-CA": francais }, version: trouve.version + 1 };
    this.auteurs.set(catalogue, { auteur, modifieLe });
  }

  listerValeurs(catalogue: string, page: number): Promise<PageDe<ValeurCatalogue>> {
    return this.executer(() => CataloguesMemoire.paginer(this.valeursDe(catalogue), page));
  }

  listerValeursEnVigueur(catalogue: string): Promise<readonly ValeurCatalogue[]> {
    return this.executer(() => this.valeursDe(catalogue).filter((valeur) => valeur.estEnVigueur));
  }

  creerValeur(catalogue: string, nouvelle: NouvelleValeur): Promise<string> {
    return this.executer(() => {
      this.trouver(catalogue);
      CataloguesMemoire.verifier([
        ...(CODE_VALEUR.test(nouvelle.code) ? [] : [{ champ: "code", code: "referentiel.valeur.code-invalide" }]),
        ...CataloguesMemoire.erreursLibelles(nouvelle.libelles.francais),
      ]);
      if (this.valeursDe(catalogue).some((valeur) => valeur.code === nouvelle.code)) {
        throw new ErreurApi(409, "referentiel.valeur.code-deja-utilise");
      }
      const id = this.nouvelId();
      this.valeurs.push({ id, catalogueId: catalogue, code: nouvelle.code, libelles: { "fr-CA": nouvelle.libelles.francais },
        ordre: Number(nouvelle.ordre || "0"), effetDu: nouvelle.effetDu || AUJOURDHUI, effetAu: null, estEnVigueur: true, estSuspendue: false });
      return id;
    });
  }

  modifierValeur(catalogue: string, valeur: string, modification: ModificationValeur): Promise<void> {
    return this.executer(() => {
      const trouvee = this.valeurDe(catalogue, valeur);
      CataloguesMemoire.verifier(CataloguesMemoire.erreursLibelles(modification.libelles.francais));
      this.valeurs[this.valeurs.indexOf(trouvee)] = { ...trouvee, libelles: CataloguesMemoire.libelles(modification.libelles),
        ordre: Number(modification.ordre || "0") };
    });
  }

  changerDisponibilite(catalogue: string, valeur: string, changement: ChangementDisponibilite): Promise<void> {
    return this.executer(() => {
      const trouvee = this.valeurDe(catalogue, valeur);
      if (trouvee.effetAu !== null) throw new ErreurApi(422, "referentiel.valeur.retiree");
      const suspendre = changement === "suspension";
      if (trouvee.estSuspendue === suspendre) {
        throw new ErreurApi(422, suspendre ? "referentiel.valeur.deja-suspendue" : "referentiel.valeur.non-suspendue");
      }
      this.valeurs[this.valeurs.indexOf(trouvee)] = { ...trouvee, estSuspendue: suspendre, estEnVigueur: !suspendre };
    });
  }

  retirerValeur(catalogue: string, valeur: string, date: string): Promise<void> {
    return this.executer(() => {
      if (date === "") {
        throw new ErreurApi(400, "commun.validation.invalide", [{ champ: "date", code: "referentiel.valeur.date-requise" }]);
      }
      const trouvee = this.valeurDe(catalogue, valeur);
      if (trouvee.effetAu !== null) throw new ErreurApi(422, "referentiel.valeur.retiree");
      this.valeurs[this.valeurs.indexOf(trouvee)] = { ...trouvee, effetAu: date, estEnVigueur: date > AUJOURDHUI };
    });
  }

  listerCorrespondances(catalogue: string, page: number): Promise<PageDe<Correspondance>> {
    return this.executer(() => {
      this.trouver(catalogue);
      return CataloguesMemoire.paginer(this.correspondances.filter((correspondance) => correspondance.catalogueId === catalogue), page);
    });
  }

  creerCorrespondance(catalogue: string, nouvelle: NouvelleCorrespondance): Promise<string> {
    return this.executer(() => {
      this.trouver(catalogue);
      const cible = this.valeursDe(catalogue).find((valeur) => valeur.id === nouvelle.valeurId && valeur.estEnVigueur);
      CataloguesMemoire.verifier([
        ...(nouvelle.codeSource.trim() === "" ? [{ champ: "codeSource", code: "referentiel.correspondance.code-source-invalide" }] : []),
        ...(cible === undefined ? [{ champ: "valeurId", code: "referentiel.correspondance.valeur-requise" }] : []),
      ]);
      if (this.correspondances.some((existante) => existante.catalogueId === catalogue && existante.codeSource === nouvelle.codeSource
        && existante.systemeSource === nouvelle.systemeSource)) {
        throw new ErreurApi(409, "referentiel.correspondance.collision");
      }
      const id = this.nouvelId();
      this.correspondances.push({ id, catalogueId: catalogue, systemeSource: nouvelle.systemeSource, codeSource: nouvelle.codeSource,
        valeurId: nouvelle.valeurId, codeValeur: cible?.code ?? "", effetDu: nouvelle.effetDu || AUJOURDHUI, effetAu: null,
        estEnVigueur: true });
      return id;
    });
  }

  private valeursDe(catalogue: string): ValeurCatalogue[] {
    this.trouver(catalogue);
    return this.valeurs.filter((valeur) => valeur.catalogueId === catalogue).sort((a, b) => a.ordre - b.ordre);
  }

  private valeurDe(catalogue: string, valeur: string): ValeurCatalogue {
    const trouvee = this.valeursDe(catalogue).find((candidate) => candidate.id === valeur);
    if (trouvee === undefined) throw new ErreurApi(404, "referentiel.valeur.introuvable");
    return trouvee;
  }

  private static libelles(saisis: LibellesSaisis): Record<string, string> {
    return saisis.anglais.trim() === "" ? { "fr-CA": saisis.francais } : { "fr-CA": saisis.francais, "en-CA": saisis.anglais };
  }

  private trouver(id: string): Catalogue {
    const catalogue = this.catalogues.find((candidat) => candidat.id === id);
    if (catalogue === undefined) throw new ErreurApi(404, "referentiel.catalogue.introuvable");
    return catalogue;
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

  private static paginer<T>(elements: readonly T[], page: number): PageDe<T> {
    return { elements: elements.slice((page - 1) * TAILLE, page * TAILLE), page, totalPages: Math.ceil(elements.length / TAILLE) };
  }

  private static erreursLibelles(francais: string): Erreurs {
    return francais.trim() === "" ? [{ champ: "libelles", code: "referentiel.libelles.francais-requis" }] : [];
  }

  private static verifier(erreurs: Erreurs): void {
    if (erreurs.length > 0) throw new ErreurApi(400, "commun.validation.invalide", erreurs);
  }
}
