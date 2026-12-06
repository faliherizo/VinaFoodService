/**
 * IndexedDB factice (jsdom n'en fournit pas et `fake-indexeddb` n'est pas une dépendance du projet) : bases, magasins et requêtes
 * asynchrones réduits à ce qu'emploie `StockageIndexedDb` ; `echouer` fait échouer l'ouverture ou les requêtes suivantes,
 * `estMuet` sans erreur fournie.
 */
type Magasin = Map<IDBValidKey, unknown>;

/** Échec simulé : aucun, avec une erreur nommée, ou muet (le navigateur ne fournit pas d'erreur). */
type Echec = "aucun" | "nomme" | "muet";

interface RequeteFactice<T> {
  result: T;
  error: DOMException | null;
  onsuccess: (() => void) | null;
  onerror: (() => void) | null;
  onupgradeneeded?: (() => void) | null;
}

function requete<T>(calcul: () => T, echec: Echec, avant?: (requete: RequeteFactice<T>) => void): RequeteFactice<T> {
  const resultat: RequeteFactice<T> = { result: undefined as T, error: null, onsuccess: null, onerror: null };
  setTimeout(() => {
    if (echec !== "aucun") {
      resultat.error = echec === "muet" ? null : new DOMException("échec", "UnknownError");
      resultat.onerror?.();
      return;
    }
    resultat.result = calcul();
    avant?.(resultat);
    resultat.onsuccess?.();
  }, 0);
  return resultat;
}

export class IndexedDbFactice {
  readonly bases = new Map<string, Map<string, Magasin>>();
  echouer: "ouverture" | "requete" | null = null;
  estMuet = false;

  private echec(cible: "ouverture" | "requete"): Echec {
    if (this.echouer !== cible) return "aucun";
    return this.estMuet ? "muet" : "nomme";
  }

  readonly fabrique = (): IDBFactory => ({ open: (nom: string) => this.ouvrir(nom) }) as unknown as IDBFactory;

  private ouvrir(nom: string): RequeteFactice<unknown> {
    const estNouvelle = !this.bases.has(nom);
    const magasins = this.bases.get(nom) ?? new Map<string, Magasin>();
    this.bases.set(nom, magasins);
    const base = {
      createObjectStore: (magasin: string) => { magasins.set(magasin, new Map()); },
      transaction: (magasin: string) => ({ objectStore: () => this.magasin(magasins, magasin) }),
    };
    return requete(() => base, this.echec("ouverture"), (enCours) => { if (estNouvelle) enCours.onupgradeneeded?.(); });
  }

  private magasin(magasins: Map<string, Magasin>, nom: string) {
    const contenu = magasins.get(nom) ?? new Map<IDBValidKey, unknown>();
    const echoue = () => this.echec("requete");
    return {
      get: (cle: IDBValidKey) => requete(() => contenu.get(cle), echoue()),
      put: (valeur: unknown, cle: IDBValidKey) => requete(() => contenu.set(cle, valeur), echoue()),
      clear: () => requete(() => { contenu.clear(); }, echoue()),
    };
  }
}
