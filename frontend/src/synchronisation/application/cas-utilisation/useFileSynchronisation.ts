import { createContext, useContext } from "react";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { EtatReseau } from "../../../commun/application/port/EtatReseau";
import type { FournisseurJeton } from "../../../commun/application/port/FournisseurJeton";
import type { StockageLocal } from "../../../commun/application/port/StockageLocal";
import type {
  ChargeOperation, ChoixConflit, CompteHorsLigne, CongelationHorsLigne, ConstatHorsLigne, EtatSynchronisation, LotHorsLigne,
  OperationLocale, PaquetSite, ProductionHorsLigne, SiteSynchronisable, SortieCongelationHorsLigne, SurplusHorsLigne,
} from "../../domaine/modele/Synchronisation";
import {
  appliquerResultats, enAttente, enConflit, productionLue, resoudre, TAILLE_LOT, versionAttendue,
} from "../../domaine/regle/synchronisation";
import type { OutilsSynchronisation } from "../port/OutilsSynchronisation";
import type { SynchronisationGateway } from "../port/SynchronisationGateway";

/** Codes d'erreur de la synchronisation, traduits par l'écran (`commun.erreur.synchronisation.*`). */
export const ERREUR_RESEAU = "synchronisation.reseau";
export const ERREUR_REAUTHENTIFICATION = "synchronisation.reauthentification";
export const ERREUR_STOCKAGE = "synchronisation.stockage";

const OPERATIONS = "operations";
const PAQUET = "paquet";
const NON_AUTHENTIFIE = 401;

const ETAT_INITIAL: EtatSynchronisation = {
  estEnLigne: false, estChargee: false, operations: [], paquet: null, progression: null, derniereSynchronisation: null, erreur: null,
};

/** Ports de la file : serveur, stockage chiffré d'un tenant, réseau, session (jeton), horloge et clés. */
export interface DependancesFile {
  readonly gateway: SynchronisationGateway;
  readonly stockage: (locataire: string) => StockageLocal;
  readonly reseau: EtatReseau;
  readonly session: FournisseurJeton;
  readonly outils: OutilsSynchronisation;
}

/** Saisie hors ligne, sans ce que la file déduit des données téléchargées (version lue, instant de lecture). */
export type ConstatSaisi = Omit<ConstatHorsLigne, "versionLue">;
export type CompteSaisi = Omit<CompteHorsLigne, "luLe">;
export type ProductionSaisie = Omit<ProductionHorsLigne, "luLe" | "siteId" | "jour">;
export type SurplusSaisi = Omit<SurplusHorsLigne, "siteId" | "jour">;
export type CongelationSaisie = Omit<CongelationHorsLigne, "siteId">;
export type SortieSaisie = Omit<SortieCongelationHorsLigne, "luLe">;
export type LotSaisi = Omit<LotHorsLigne, "siteId">;

function codeDErreur(erreur: unknown): string {
  if (erreur instanceof ErreurApi) return erreur.statut === NON_AUTHENTIFIE ? ERREUR_REAUTHENTIFICATION : erreur.code;
  return ERREUR_RESEAU;
}

/**
 * File de synchronisation de la tablette (VF-15 ; ADR 0102, 0153). Les saisies sont conservées chiffrées par tenant, puis rejouées
 * dans l'ordre, par lots, dès que le réseau et une session ouverte le permettent : un jeton expiré laisse la file intacte jusqu'à la
 * réauthentification. Un conflit attend le choix explicite de la personne ; rien n'est écrasé en silence.
 */
export class FileSynchronisation {
  private etat: EtatSynchronisation = ETAT_INITIAL;
  private readonly ecouteurs = new Set<() => void>();
  private stockage: StockageLocal | null = null;
  private locataire: string | null = null;
  private desabonnerReseau: (() => void) | null = null;
  private enCours: Promise<void> | null = null;

  constructor(private readonly dependances: DependancesFile) {}

  readonly instantane = (): EtatSynchronisation => this.etat;

  readonly abonner = (ecouteur: () => void): (() => void) => {
    this.ecouteurs.add(ecouteur);
    return () => { this.ecouteurs.delete(ecouteur); };
  };

  /** Ouvre la file du tenant de la session (relue du stockage), suit le réseau et rejoue ce qui attend. */
  async demarrer(): Promise<void> {
    const { session, reseau } = this.dependances;
    if (!session.estOuverte() || this.locataire === session.locataire()) return;
    this.fermerReseau();
    this.locataire = session.locataire();
    this.stockage = this.dependances.stockage(this.locataire);
    const [operations, paquet] = await Promise.all([this.stockage.lire<OperationLocale[]>(OPERATIONS),
      this.stockage.lire<PaquetSite>(PAQUET)]);
    this.desabonnerReseau = reseau.abonner(() => { void this.apresChangementReseau(); });
    this.publier({ ...ETAT_INITIAL, estChargee: true, estEnLigne: reseau.estEnLigne(), operations: operations ?? [], paquet });
    await this.synchroniser();
  }

  /** Instant courant de l'horloge injectée (échéance des données, heure des saisies). */
  maintenant(): Date {
    return this.dependances.outils.maintenant();
  }

  sites(): Promise<readonly SiteSynchronisable[]> {
    return this.dependances.gateway.sites();
  }

  /** Télécharge et conserve les données d'un site ; elles remplacent celles d'un autre site. */
  async telecharger(siteId: string): Promise<void> {
    const paquet = await this.dependances.gateway.telechargerPaquet(siteId);
    await this.conserver(PAQUET, paquet);
    this.publier({ ...this.etat, paquet, erreur: null });
  }

  async saisirConstat(constat: ConstatSaisi, designation: string): Promise<void> {
    const paquet = this.paquetRequis();
    const versionLue = versionAttendue(paquet, this.etat.operations, constat.commandeId);
    await this.saisir({ type: "CONSTAT_RECEPTION", constat: { ...constat, versionLue } }, designation);
  }

  async saisirCompte(compte: CompteSaisi, designation: string): Promise<void> {
    const paquet = this.paquetRequis();
    await this.saisir({ type: "COMPTE_INVENTAIRE", compte: { ...compte, luLe: paquet.validite.telechargeLe } }, designation);
  }

  /** Portions d'un mets du jour au site ; la version lue est la dernière saisie du serveur pour ce mets (ADR 0168). */
  async saisirProduction(production: ProductionSaisie, designation: string): Promise<void> {
    const paquet = this.paquetRequis();
    await this.saisir({ type: "PRODUCTION_REPAS", production: { ...production, ...this.repasDuJour(paquet),
      luLe: productionLue(paquet, production) ?? paquet.validite.telechargeLe } }, designation);
  }

  async saisirSurplus(surplus: SurplusSaisi, designation: string): Promise<void> {
    await this.saisir({ type: "SURPLUS_REPAS", surplus: { ...surplus, ...this.repasDuJour(this.paquetRequis()) } }, designation);
  }

  async saisirCongelation(congelation: CongelationSaisie, designation: string): Promise<void> {
    await this.saisir({ type: "CONGELATION_SURPLUS", congelation: { ...congelation, siteId: this.paquetRequis().site.id } },
      designation);
  }

  async saisirSortie(sortie: SortieSaisie, designation: string): Promise<void> {
    await this.saisir({ type: "SORTIE_CONGELATION", sortie: { ...sortie, luLe: this.paquetRequis().validite.telechargeLe } },
      designation);
  }

  async saisirLot(lot: LotSaisi, designation: string): Promise<void> {
    await this.saisir({ type: "INSCRIPTION_LOT", lot: { ...lot, siteId: this.paquetRequis().site.id } }, designation);
  }

  /** Rejoue les saisies en attente, par lots de 100, puis relit les données du site ; un seul rejeu à la fois. */
  synchroniser(): Promise<void> {
    this.enCours ??= this.rejouer().finally(() => { this.enCours = null; });
    return this.enCours;
  }

  /** Résolution explicite d'un conflit : garder la donnée du serveur abandonne la saisie ; garder la mienne la rejoue. */
  async resoudre(operationId: string, choix: ChoixConflit): Promise<void> {
    const operation = this.etat.operations.find((candidate) => candidate.id === operationId);
    if (operation?.statut !== "CONFLIT") return;
    const autres = this.etat.operations.filter((candidate) => candidate.id !== operationId);
    const { outils } = this.dependances;
    const resolue = resoudre(operation, choix, { cle: outils.cle(), paquet: this.paquetRequis(), operations: autres,
      maintenant: outils.maintenant() });
    await this.remplacerOperations(resolue === null ? autres : [...autres, resolue]);
    await this.synchroniser();
  }

  /** Retire de l'écran une saisie refusée par le serveur (la personne en a pris connaissance). */
  async retirer(operationId: string): Promise<void> {
    await this.remplacerOperations(this.etat.operations.filter((operation) => operation.id !== operationId
      || operation.statut !== "REFUSEE"));
  }

  /**
   * Fin de session : la file cesse de suivre le réseau ; le stockage du tenant est effacé s'il n'y reste ni saisie en attente ni
   * conflit (sinon il les garde, chiffrés, pour la prochaine session).
   */
  async fermer(): Promise<void> {
    this.fermerReseau();
    const aConserver = enAttente(this.etat.operations).length + enConflit(this.etat.operations).length > 0;
    if (!aConserver) await this.stockage?.effacer();
    this.stockage = null;
    this.locataire = null;
    this.publier(ETAT_INITIAL);
  }

  private async saisir(charge: ChargeOperation, designation: string): Promise<void> {
    const { outils } = this.dependances;
    const operation: OperationLocale = { id: outils.cle(), siteId: this.paquetRequis().site.id, saisieLe: outils.maintenant().toISOString(),
      designation, charge, statut: "EN_ATTENTE", code: null, conflit: null };
    await this.remplacerOperations([...this.etat.operations, operation]);
    await this.synchroniser();
  }

  private async rejouer(): Promise<void> {
    if (!this.peutEnvoyer()) return;
    const lots = this.lots();
    if (lots.length === 0) return;
    const total = lots.reduce((somme, lot) => somme + lot.length, 0);
    this.publier({ ...this.etat, progression: { faites: 0, total }, erreur: null });
    try {
      await this.envoyer(lots, total);
      await this.relirePaquet();
      this.publier({ ...this.etat, progression: null, derniereSynchronisation: this.dependances.outils.maintenant().toISOString() });
    } catch (erreur) {
      this.publier({ ...this.etat, progression: null, erreur: codeDErreur(erreur) });
    }
  }

  private async envoyer(lots: readonly (readonly OperationLocale[])[], total: number): Promise<void> {
    let faites = 0;
    for (const lot of lots) {
      const resultats = await this.dependances.gateway.envoyerLot(lot);
      await this.remplacerOperations(appliquerResultats(this.etat.operations, resultats));
      faites += lot.length;
      this.publier({ ...this.etat, progression: { faites, total } });
    }
  }

  private lots(): readonly (readonly OperationLocale[])[] {
    const attente = enAttente(this.etat.operations);
    return Array.from({ length: Math.ceil(attente.length / TAILLE_LOT) },
      (_, indice) => attente.slice(indice * TAILLE_LOT, (indice + 1) * TAILLE_LOT));
  }

  private async relirePaquet(): Promise<void> {
    const paquet = this.etat.paquet;
    if (paquet !== null) await this.telecharger(paquet.site.id);
  }

  private peutEnvoyer(): boolean {
    return this.stockage !== null && this.dependances.reseau.estEnLigne() && this.dependances.session.estOuverte();
  }

  private async apresChangementReseau(): Promise<void> {
    this.publier({ ...this.etat, estEnLigne: this.dependances.reseau.estEnLigne() });
    await this.synchroniser();
  }

  /** Site et jour du registre de production téléchargé (le jour du serveur, au fuseau du tenant). */
  private repasDuJour(paquet: PaquetSite): { readonly siteId: string; readonly jour: string } {
    if (paquet.production === null) throw new Error("Registre de production absent des données du site.");
    return { siteId: paquet.site.id, jour: paquet.production.jour };
  }

  private paquetRequis(): PaquetSite {
    if (this.etat.paquet === null) throw new Error("Données du site absentes : télécharger un site avant de saisir.");
    return this.etat.paquet;
  }

  private async remplacerOperations(operations: readonly OperationLocale[]): Promise<void> {
    await this.conserver(OPERATIONS, operations);
    this.publier({ ...this.etat, operations });
  }

  private async conserver(nom: string, valeur: unknown): Promise<void> {
    if (this.stockage === null) throw new Error(ERREUR_STOCKAGE);
    await this.stockage.ecrire(nom, valeur);
  }

  private fermerReseau(): void {
    this.desabonnerReseau?.();
    this.desabonnerReseau = null;
  }

  private publier(etat: EtatSynchronisation): void {
    this.etat = etat;
    this.ecouteurs.forEach((ecouteur) => { ecouteur(); });
  }
}

export const ContexteSynchronisation = createContext<FileSynchronisation | null>(null);

/** File de synchronisation de l'application (une par onglet, composée à la racine). */
export function useFileSynchronisation(): FileSynchronisation {
  const file = useContext(ContexteSynchronisation);
  if (file === null) throw new Error("ContexteSynchronisation absent : composer l'application avec ses fournisseurs.");
  return file;
}
