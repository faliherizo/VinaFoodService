import type { SynchronisationGateway } from "../synchronisation/application/port/SynchronisationGateway";
import type {
  OperationLocale, PaquetSite, ResultatSynchronisation, SiteSynchronisable,
} from "../synchronisation/domaine/modele/Synchronisation";
import { PAQUET } from "./donneesSynchronisation";

/**
 * Serveur de synchronisation en mémoire : sites et paquet fixes, idempotence par clé d'opération (un rejeu rend « déjà
 * appliquée ») ; `reponses` force le statut d'une opération ; `echec` fait échouer le prochain envoi, `echecTelechargement`
 * chaque téléchargement.
 */
export class SynchronisationMemoire implements SynchronisationGateway {
  readonly lots: (readonly OperationLocale[])[] = [];
  readonly appliquees = new Set<string>();
  readonly reponses = new Map<string, Omit<ResultatSynchronisation, "operationId">>();
  echec: Error | null = null;
  echecTelechargement: Error | null = null;
  telechargements = 0;

  constructor(private paquet: PaquetSite = PAQUET,
    private readonly listeSites: readonly SiteSynchronisable[] = [{ id: "site-nord", nom: "Camp Nord" },
      { id: "site-sud", nom: "Chantier Sud" }]) {}

  sites(): Promise<readonly SiteSynchronisable[]> {
    return Promise.resolve(this.listeSites);
  }

  telechargerPaquet(siteId: string): Promise<PaquetSite> {
    if (this.echecTelechargement !== null) return Promise.reject(this.echecTelechargement);
    this.telechargements += 1;
    const site = this.listeSites.find((candidat) => candidat.id === siteId) ?? this.paquet.site;
    return Promise.resolve({ ...this.paquet, site });
  }

  remplacerPaquet(paquet: PaquetSite): void {
    this.paquet = paquet;
  }

  envoyerLot(operations: readonly OperationLocale[]): Promise<readonly ResultatSynchronisation[]> {
    if (this.echec !== null) {
      const echec = this.echec;
      this.echec = null;
      return Promise.reject(echec);
    }
    this.lots.push(operations);
    return Promise.resolve(operations.map((operation) => this.resultat(operation)));
  }

  private resultat(operation: OperationLocale): ResultatSynchronisation {
    const force = this.reponses.get(operation.id);
    if (force !== undefined) return { operationId: operation.id, ...force };
    const statut = this.appliquees.has(operation.id) ? "DOUBLON" : "APPLIQUEE";
    this.appliquees.add(operation.id);
    return { operationId: operation.id, statut, code: null, version: null, conflit: null };
  }
}
