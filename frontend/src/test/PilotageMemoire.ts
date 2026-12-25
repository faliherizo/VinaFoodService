import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";
import type { PilotageGateway } from "../pilotage/application/port/PilotageGateway";
import type {
  AbonnementsRoles, AccuseAlerte, Alerte, AvisAlerte, CanalAvis, ChoixCanalAvis, CibleAbonnement, DenreeAlerte, FiltresAlertes,
  MesAbonnements, PageAlertes, PageAvis, ParametresAlertes, PlafondCourriels, SaisieParametresAlertes,
} from "../pilotage/domaine/modele/Alerte";
import type {
  EvolutionCouts, FormatExport, LigneRapport, ParametresRapport, RapportCouts, ReferencesPilotage,
} from "../pilotage/domaine/modele/Rapport";
import type { ChoixTableau, IndicateurTableau, TableauDeBordPilotage } from "../pilotage/domaine/modele/TableauDeBord";
import type {
  Anomalie, FiltresAnomalies, PageAnomalies, ParametresAnomalies, SaisieParametresAnomalies, TraitementAnomalie,
} from "../pilotage/domaine/modele/Anomalie";

const TAILLE = 20;

/** Ligne vide de la doublure : aucun montant, aucune attribution. */
export const LIGNE_VIDE: LigneRapport = { cle: null, libelle: null, montantA: 0, montantB: null, ecart: null, ecartPourcentage: null,
  quantiteA: 0, quantiteB: null, coutUnitaireA: null, coutUnitaireB: null, ecartMoyenne: null, partielA: false, partielB: false,
  attribution: null };

const AXES_PRODUCTION = ["RECETTE", "MENU", "SITE", "PRESTATAIRE", "ORGANISATION"] as const;
const AXES_SITE = ["SITE", "PRESTATAIRE", "ORGANISATION"] as const;

/** Références de la doublure : les cinq rapports, chacun avec ses axes admis (VF-51). */
export const REFERENCES_PILOTAGE: ReferencesPilotage = { sites: [{ id: "s-camp", nom: "Camp Lac-Vert" }, { id: "s-caf", nom: "Cafétéria" }],
  organisationEntiere: true, rapports: ["SERVI", "PERTES", "ACHATS", "VALEUR_INVENTAIRE", "COUT_CONVIVE"],
  periodicites: ["QUOTIDIENNE", "HEBDOMADAIRE", "MENSUELLE", "TRIMESTRIELLE", "ANNUELLE"],
  axes: [...AXES_PRODUCTION, "FOURNISSEUR", "FAMILLE", "CAUSE", "CATEGORIE"],
  axesParRapport: { SERVI: AXES_PRODUCTION, PERTES: [...AXES_PRODUCTION, "CAUSE", "CATEGORIE"],
    ACHATS: ["RECETTE", "SITE", "PRESTATAIRE", "ORGANISATION", "FOURNISSEUR", "FAMILLE"], VALEUR_INVENTAIRE: AXES_SITE,
    COUT_CONVIVE: AXES_SITE } };

const SEMAINE = { debut: "2026-11-30", fin: "2026-12-06" };

/** Indicateur disponible de la doublure, à compléter. */
export function indicateurTableau(code: string, valeurs: Partial<IndicateurTableau> = {}): IndicateurTableau {
  return { code, unite: "NOMBRE", horizon: "INSTANT", disponible: true, motif: null, periode: { debut: "2026-12-05", fin: "2026-12-05" },
    periodeComparee: null, nombreSites: 2, valeur: 3, valeurComparee: null, partiel: false, facteurs: [], parSite: [], devise: null, ...valeurs };
}

/** Tableau du gestionnaire de la doublure : coût servi comparé, présences du jour, commandes à valider ventilées par site. */
export const TABLEAU_GESTIONNAIRE: TableauDeBordPilotage = {
  profil: "GESTIONNAIRE", profils: ["TERRAIN", "GESTIONNAIRE", "DIRECTION"], periode: SEMAINE, periodeComparee: null, siteId: null,
  sites: REFERENCES_PILOTAGE.sites,
  indicateurs: [
    indicateurTableau("COUTS_SERVIS", { unite: "MONTANT", horizon: "PERIODE", periode: SEMAINE, valeur: 14.82, partiel: true,
      facteurs: [{ code: "MONTANT", valeur: 9070.5 }, { code: "PORTIONS", valeur: 612 }, { code: "METS_NON_CHIFFRES", valeur: 1 }],
      parSite: [{ siteId: "s-camp", nom: "Camp Lac-Vert", valeur: 14.1 }, { siteId: "s-caf", nom: "Cafétéria", valeur: 13.4 }] }),
    indicateurTableau("PRESENCES_PREVUES", { unite: "PERSONNES", horizon: "JOUR", valeur: 612,
      parSite: [{ siteId: "s-camp", nom: "Camp Lac-Vert", valeur: 400 }, { siteId: "s-caf", nom: "Cafétéria", valeur: 212 }] }),
    indicateurTableau("COMMANDES_A_VALIDER", { parSite: [{ siteId: "s-caf", nom: "Cafétéria", valeur: 3 }] }),
  ],
  composition: null,
};

/** Alerte de la doublure, à compléter : lot périmé de farine au camp. */
export function alerteDoublure(valeurs: Partial<Alerte> = {}): Alerte {
  return { cle: "DATE_LIMITE:LOT:l-1:2026-12-04", type: "DATE_LIMITE", gravite: "CRITIQUE", etat: "NOUVELLE", siteId: "s-camp",
    nomSite: "Camp Lac-Vert", objetId: "l-1", nomObjet: "Farine tout usage", echeance: "2026-12-04",
    facteurs: [{ code: "PEREMPTION", valeur: "2026-12-04" }, { code: "JOURS_RESTANTS", valeur: "-1" }, { code: "UNITE", valeur: "KG" }],
    ecran: "LOTS", ...valeurs };
}

/** Abonnement de la doublure (VF-50) : date limite suivie au Camp Lac-Vert ; surplus et date limite lisibles au camp, budget à la cafétéria. */
export const MES_ABONNEMENTS: MesAbonnements = { cibles: [{ siteId: "s-camp", type: "DATE_LIMITE" }],
  sites: [{ id: "s-camp", nom: "Camp Lac-Vert", types: ["DATE_LIMITE", "SURPLUS"] }, { id: "s-caf", nom: "Cafétéria", types: ["BUDGET"] }] };

/** Abonnements des rôles de la doublure : le chef suit les stocks critiques partout, le gérant rien. */
export const ABONNEMENTS_ROLES: AbonnementsRoles = { sites: REFERENCES_PILOTAGE.sites, roles: [
  { id: "r-chef", nom: "Chef cuisinier", cibles: [{ siteId: null, type: "INVENTAIRE_CRITIQUE" }] },
  { id: "r-gerant", nom: "Gérant prestataire", cibles: [] }] };

/** Canal de la doublure (VF-59) : sans adresse, donc sans courriel possible. */
export const CANAL_AVIS: CanalAvis = { adresse: null, courriel: false, consentiLe: null, retireLe: null, langue: "fr-CA",
  plafondQuotidien: 4 };

/** Plafond de la doublure (VF-59) : 4 par défaut, de 1 à 24. */
export const PLAFOND_COURRIELS: PlafondCourriels = { plafondQuotidien: 4, minimum: 1, maximum: 24 };

/** Avis de la doublure, à compléter : date limite au Camp Lac-Vert, non lu. */
export function avisDoublure(valeurs: Partial<AvisAlerte> = {}): AvisAlerte {
  return { id: "a-1", type: "DATE_LIMITE", siteId: "s-camp", nomSite: "Camp Lac-Vert", lien: "/alertes?site=s-camp&type=DATE_LIMITE",
    emisLe: "2026-12-04T13:05:00Z", lu: false, ...valeurs };
}

/** Paramètres d'alertes de la doublure : réglages par défaut, un niveau critique de farine pour tous les sites, version 2. */
export const PARAMETRES_ALERTES: ParametresAlertes = {
  reglages: [
    { type: "UTILISER_EN_PRIORITE", actif: true, seuil: 3, unite: "JOURS", minimum: 1, maximum: 90, parDefaut: 3 },
    { type: "DATE_LIMITE", actif: true, seuil: 1, unite: "JOURS", minimum: 0, maximum: 30, parDefaut: 1 },
    { type: "SURPLUS", actif: true, seuil: 1, unite: "PORTIONS", minimum: 1, maximum: 10000, parDefaut: 1 },
    { type: "INVENTAIRE_CRITIQUE", actif: true, seuil: 20, unite: "POURCENTAGE", minimum: 0, maximum: 100, parDefaut: 20 },
    { type: "ECART", actif: false, seuil: 10, unite: "POURCENTAGE", minimum: 1, maximum: 100, parDefaut: 10 },
  ],
  niveaux: [{ denreeId: "d-farine", nomDenree: "Farine tout usage", uniteId: "u-kg", siteId: null, quantite: 20 }],
  version: 2,
};

const SANS_FENETRE = { valeur: 0, unite: "SANS_OBJET", minimum: 0, maximum: 0, parDefaut: 0 } as const;

/**
 * Paramètres d'anomalies de la doublure : un type à fenêtre, un type sans fenêtre désactivé, un contrôle VF-39, le prix facturé (VF-60,
 * tolérance en montant pour second réglage) ; version 3.
 */
export const PARAMETRES_ANOMALIES: ParametresAnomalies = {
  reglages: [
    { type: "CORRECTIONS_REPETEES", actif: true, seuil: { valeur: 3, unite: "CORRECTIONS", minimum: 2, maximum: 20, parDefaut: 3 },
      fenetre: { valeur: 24, unite: "HEURES", minimum: 1, maximum: 168, parDefaut: 24 } },
    { type: "MODIFICATION_TARDIVE", actif: false, seuil: { valeur: 3, unite: "JOURS", minimum: 1, maximum: 60, parDefaut: 3 },
      fenetre: SANS_FENETRE },
    { type: "PRIX_RECU_HORS_INTERVALLE", actif: true, seuil: { valeur: 10, unite: "POURCENTAGE", minimum: 1, maximum: 100, parDefaut: 10 },
      fenetre: SANS_FENETRE },
    { type: "PRIX_FACTURE_HORS_CONVENU", actif: true, seuil: { valeur: 2, unite: "POURCENTAGE", minimum: 0, maximum: 100, parDefaut: 2 },
      fenetre: { valeur: 0, unite: "MONTANT", minimum: 0, maximum: 10000, parDefaut: 0 } },
  ],
  version: 3,
};

/** Données servies par la doublure. */
export interface DonneesPilotage {
  readonly references?: ReferencesPilotage;
  /** Lignes consolidées (paginées par 20) et total ; sans lignes : « aucune donnée ». */
  readonly lignes?: readonly LigneRapport[];
  readonly total?: LigneRapport;
  readonly evolution?: EvolutionCouts["points"];
  /** Le rapport échoue de cette erreur (ex. 400 par champ). */
  readonly refusRapport?: Error;
  readonly refusExport?: Error;
  readonly panneReferences?: Error;
  readonly panneEvolution?: Error;
  /** L'export ne répond jamais : l'écran reste « en préparation ». */
  readonly exportSuspendu?: boolean;
  /** Tableau de bord rendu, quel que soit le choix (le profil et le site demandés y sont reportés s'ils sont donnés). */
  readonly tableau?: TableauDeBordPilotage;
  readonly panneTableau?: Error;
  /** Alertes servies (paginées par la taille demandée) ; sources indisponibles annoncées. */
  readonly alertes?: readonly Alerte[];
  readonly sitesAlertes?: PageAlertes["sites"];
  readonly indisponibles?: readonly string[];
  readonly panneAlertes?: Error;
  readonly refusAccuse?: Error;
  readonly parametresAlertes?: ParametresAlertes;
  readonly refusParametres?: Error;
  readonly denrees?: readonly DenreeAlerte[];
  /** Abonnement, abonnements des rôles et avis servis (VF-50). */
  readonly mesAbonnements?: MesAbonnements;
  readonly abonnementsRoles?: AbonnementsRoles;
  readonly avis?: readonly AvisAlerte[];
  readonly panneAvis?: Error;
  /** Le compteur des avis non lus de l'en-tête échoue de cette erreur (VF-56). */
  readonly panneCompteurAvis?: Error;
  /** Canal de mes avis servi (VF-59) : sans adresse et sans courriel par défaut. */
  readonly canalAvis?: CanalAvis;
  readonly refusCanal?: Error;
  readonly plafondCourriels?: PlafondCourriels;
  readonly refusPlafond?: Error;
  readonly refusAbonnement?: Error;
  readonly panneAbonnements?: Error;
  /** Anomalies servies (paginées par la taille demandée), premier jour examiné et détecteurs indisponibles annoncés. */
  readonly anomalies?: readonly Anomalie[];
  readonly detecteursIndisponibles?: readonly string[];
  readonly panneAnomalies?: Error;
  readonly refusTraitement?: Error;
  /** L'export CSV des anomalies est refusé de cette erreur, ou reste en préparation (VF-83). */
  readonly refusExportAnomalies?: Error;
  readonly exportAnomaliesSuspendu?: boolean;
  readonly parametresAnomalies?: ParametresAnomalies;
  /** Repas exclus des calculs annoncés par l'explication du rapport. */
  readonly repasExclus?: number;
  /** Jours de site comptés en présences prévues, annoncés par l'explication du coût par convive (VF-51). */
  readonly joursPresencesPrevues?: number;
  /** Tranches de prestataire lues, annoncées par l'explication du rapport (VF-98). */
  readonly tranches?: number;
  readonly panneParametresAnomalies?: Error;
  readonly refusParametresAnomalies?: Error;
}

/** Anomalie de la doublure, à compléter : présences hors norme du dîner au Camp Lac-Vert, à examiner. */
export function anomalieDoublure(valeurs: Partial<Anomalie> = {}): Anomalie {
  return { cle: "ECART_HORS_NORME|s-camp|2026-12-03|diner", type: "ECART_HORS_NORME", gravite: "AVERTISSEMENT", etat: "A_EXAMINER",
    siteId: "s-camp", nomSite: "Camp Lac-Vert", cleObjet: "s-camp|2026-12-03|diner", nomObjet: "Dîner", jour: "2026-12-03",
    facteurs: [{ code: "VALEUR", valeur: "310" }, { code: "MEDIANE", valeur: "146" }, { code: "SAISIE_LE", valeur: "2026-12-04T13:05:00Z" }],
    faussees: ["PREVISION_PRESENCES", "COUT_PAR_REPAS"], ecran: "PRESENCES", ...valeurs };
}

/** Période mensuelle, trimestrielle ou annuelle contenant le jour (les autres périodicités rendent le jour même). */
function periodeDe(periodicite: ParametresRapport["periodicite"], jour: string): { debut: string; fin: string } {
  const [annee = "2026", mois = "01"] = jour.split("-");
  if (periodicite === "ANNUELLE") return { debut: `${annee}-01-01`, fin: `${annee}-12-31` };
  if (periodicite === "MENSUELLE") {
    const dernier = new Date(Number(annee), Number(mois), 0).getDate();
    return { debut: `${annee}-${mois}-01`, fin: `${annee}-${mois}-${String(dernier)}` };
  }
  return { debut: jour, fin: jour };
}

/** Doublure en mémoire de l'API du pilotage : mémorise les demandes, rend les lignes fournies par pages de 20. */
interface FluxTenu {
  readonly surNombre: (nombre: number) => void;
  readonly fin: (erreur?: Error) => void;
}

export class PilotageMemoire implements PilotageGateway {
  readonly demandes: { parametres: ParametresRapport; page: number }[] = [];
  readonly exports: { parametres: ParametresRapport; format: FormatExport }[] = [];
  readonly choixTableau: ChoixTableau[] = [];
  readonly demandesAlertes: { filtres: FiltresAlertes; page: number; taille: number }[] = [];
  readonly accuses: AccuseAlerte[] = [];
  readonly remplacements: { saisie: SaisieParametresAlertes; version: number }[] = [];
  readonly recherches: string[] = [];
  readonly abonnements: (readonly CibleAbonnement[])[] = [];
  readonly abonnementsDeRoles: { roleId: string; cibles: readonly CibleAbonnement[] }[] = [];
  readonly demandesAvis: { page: number; taille: number }[] = [];
  readonly lus = new Set<string>();
  /** Lectures du compteur de l'en-tête (VF-56) : une relecture suit chaque « Marquer comme lu ». */
  lecturesCompteurAvis = 0;
  /** Ouvertures du flux du compteur (VF-77) ; un flux reste ouvert jusqu'à son interruption ou `couperFlux`. */
  ouverturesFlux = 0;
  private readonly flux = new Set<FluxTenu>();
  private refusFlux: Error | undefined;
  /** Choix du canal et plafonds transmis (VF-59). */
  readonly choixCanal: ChoixCanalAvis[] = [];
  readonly plafonds: number[] = [];
  readonly demandesAnomalies: { filtres: FiltresAnomalies; page: number; taille: number }[] = [];
  /** Filtres de chaque export CSV des anomalies demandé (VF-83). */
  readonly exportsAnomalies: FiltresAnomalies[] = [];
  readonly traitements: TraitementAnomalie[] = [];
  readonly remplacementsAnomalies: { saisie: SaisieParametresAnomalies; version: number }[] = [];

  constructor(private readonly donnees: DonneesPilotage = {}) {}

  references(): Promise<ReferencesPilotage> {
    if (this.donnees.panneReferences !== undefined) return Promise.reject(this.donnees.panneReferences);
    return Promise.resolve(this.donnees.references ?? REFERENCES_PILOTAGE);
  }

  rapport(parametres: ParametresRapport, page: number): Promise<RapportCouts> {
    this.demandes.push({ parametres, page });
    if (this.donnees.refusRapport !== undefined) return Promise.reject(this.donnees.refusRapport);
    const lignes = this.donnees.lignes ?? [];
    const compare = parametres.periodeB !== "";
    return Promise.resolve({
      rapport: parametres.rapport, periodicite: parametres.periodicite, axe: parametres.axe,
      periodeA: periodeDe(parametres.periodicite, parametres.periodeA),
      periodeB: compare ? periodeDe(parametres.periodicite, parametres.periodeB) : null,
      total: this.donnees.total ?? LIGNE_VIDE,
      lignes: { elements: lignes.slice((page - 1) * TAILLE, page * TAILLE), page, totalPages: Math.max(1, Math.ceil(lignes.length / TAILLE)) },
      explication: { methode: "SEQUENTIELLE", dateReferenceA: periodeDe(parametres.periodicite, parametres.periodeA).fin,
        dateReferenceB: compare ? periodeDe(parametres.periodicite, parametres.periodeB).fin : null, metsNonChiffres: 1,
        pertesNonValorisees: 2, repasExclus: this.donnees.repasExclus ?? 0,
        joursPresencesPrevues: this.donnees.joursPresencesPrevues ?? 0, tranches: this.donnees.tranches ?? 0 },
    });
  }

  evolution(parametres: ParametresRapport): Promise<EvolutionCouts> {
    if (this.donnees.panneEvolution !== undefined) return Promise.reject(this.donnees.panneEvolution);
    return Promise.resolve({ rapport: parametres.rapport, periodicite: parametres.periodicite, points: this.donnees.evolution ?? [] });
  }

  exporter(parametres: ParametresRapport, format: FormatExport): Promise<FichierTelecharge> {
    this.exports.push({ parametres, format });
    if (this.donnees.exportSuspendu === true) return new Promise(() => undefined);
    if (this.donnees.refusExport !== undefined) return Promise.reject(this.donnees.refusExport);
    return Promise.resolve({ nom: `rapport-couts.${format}`, contenu: new Blob(["rapport"]) });
  }

  tableauDeBord(choix: ChoixTableau): Promise<TableauDeBordPilotage> {
    this.choixTableau.push(choix);
    if (this.donnees.panneTableau !== undefined) return Promise.reject(this.donnees.panneTableau);
    const tableau = this.donnees.tableau ?? TABLEAU_GESTIONNAIRE;
    return Promise.resolve({ ...tableau, profil: choix.profil ?? tableau.profil,
      siteId: choix.siteId ?? (choix.profil === "TERRAIN" ? tableau.sites[0]?.id ?? null : tableau.siteId) });
  }

  alertes(filtres: FiltresAlertes, page: number, taille: number): Promise<PageAlertes> {
    this.demandesAlertes.push({ filtres, page, taille });
    if (this.donnees.panneAlertes !== undefined) return Promise.reject(this.donnees.panneAlertes);
    return Promise.resolve(pageAlertesDoublure(this.donnees, filtres, page, taille));
  }

  accuser(accuse: AccuseAlerte): Promise<void> {
    this.accuses.push(accuse);
    return this.donnees.refusAccuse === undefined ? Promise.resolve() : Promise.reject(this.donnees.refusAccuse);
  }

  parametresAlertes(): Promise<ParametresAlertes> {
    return Promise.resolve(this.donnees.parametresAlertes ?? PARAMETRES_ALERTES);
  }

  remplacerParametresAlertes(saisie: SaisieParametresAlertes, version: number): Promise<void> {
    this.remplacements.push({ saisie, version });
    return this.donnees.refusParametres === undefined ? Promise.resolve() : Promise.reject(this.donnees.refusParametres);
  }

  exporterAnomalies(filtres: FiltresAnomalies): Promise<FichierTelecharge> {
    this.exportsAnomalies.push(filtres);
    if (this.donnees.exportAnomaliesSuspendu === true) return new Promise(() => undefined);
    if (this.donnees.refusExportAnomalies !== undefined) return Promise.reject(this.donnees.refusExportAnomalies);
    return Promise.resolve({ nom: "anomalies-2026-11-21.csv", contenu: new Blob(["anomalies"]) });
  }

  anomalies(filtres: FiltresAnomalies, page: number, taille: number): Promise<PageAnomalies> {
    this.demandesAnomalies.push({ filtres, page, taille });
    if (this.donnees.panneAnomalies !== undefined) return Promise.reject(this.donnees.panneAnomalies);
    return Promise.resolve(pageAnomaliesDoublure(this.donnees, filtres, page, taille));
  }

  traiterAnomalie(traitement: TraitementAnomalie): Promise<void> {
    this.traitements.push(traitement);
    return this.donnees.refusTraitement === undefined ? Promise.resolve() : Promise.reject(this.donnees.refusTraitement);
  }

  parametresAnomalies(): Promise<ParametresAnomalies> {
    if (this.donnees.panneParametresAnomalies !== undefined) return Promise.reject(this.donnees.panneParametresAnomalies);
    return Promise.resolve(this.donnees.parametresAnomalies ?? PARAMETRES_ANOMALIES);
  }

  remplacerParametresAnomalies(saisie: SaisieParametresAnomalies, version: number): Promise<void> {
    this.remplacementsAnomalies.push({ saisie, version });
    return this.donnees.refusParametresAnomalies === undefined ? Promise.resolve() : Promise.reject(this.donnees.refusParametresAnomalies);
  }

  mesAbonnements(): Promise<MesAbonnements> {
    if (this.donnees.panneAbonnements !== undefined) return Promise.reject(this.donnees.panneAbonnements);
    return Promise.resolve(this.donnees.mesAbonnements ?? MES_ABONNEMENTS);
  }

  remplacerMesAbonnements(cibles: readonly CibleAbonnement[]): Promise<void> {
    this.abonnements.push(cibles);
    return this.donnees.refusAbonnement === undefined ? Promise.resolve() : Promise.reject(this.donnees.refusAbonnement);
  }

  abonnementsRoles(): Promise<AbonnementsRoles> {
    if (this.donnees.panneAbonnements !== undefined) return Promise.reject(this.donnees.panneAbonnements);
    return Promise.resolve(this.donnees.abonnementsRoles ?? ABONNEMENTS_ROLES);
  }

  remplacerAbonnementsRole(roleId: string, cibles: readonly CibleAbonnement[]): Promise<void> {
    this.abonnementsDeRoles.push({ roleId, cibles });
    return this.donnees.refusAbonnement === undefined ? Promise.resolve() : Promise.reject(this.donnees.refusAbonnement);
  }

  mesAvis(page: number, taille: number): Promise<PageAvis> {
    this.demandesAvis.push({ page, taille });
    if (this.donnees.panneAvis !== undefined) return Promise.reject(this.donnees.panneAvis);
    const avis = (this.donnees.avis ?? []).map((recu) => ({ ...recu, lu: recu.lu || this.lus.has(recu.id) }));
    return Promise.resolve({ avis: avis.slice((page - 1) * taille, page * taille), page, total: avis.length,
      totalPages: Math.max(1, Math.ceil(avis.length / taille)), nonLus: avis.filter((recu) => !recu.lu).length });
  }

  marquerAvisLu(id: string): Promise<void> {
    this.lus.add(id);
    return Promise.resolve();
  }

  avisNonLus(): Promise<number> {
    this.lecturesCompteurAvis++;
    if (this.donnees.panneCompteurAvis !== undefined) return Promise.reject(this.donnees.panneCompteurAvis);
    return Promise.resolve((this.donnees.avis ?? []).filter((recu) => !recu.lu && !this.lus.has(recu.id)).length);
  }

  suivreAvisNonLus(surNombre: (nombre: number) => void, signal: AbortSignal): Promise<void> {
    this.ouverturesFlux++;
    if (this.refusFlux !== undefined) return Promise.reject(this.refusFlux);
    return new Promise((resoudre, rejeter) => {
      const tenu: FluxTenu = { surNombre, fin: (erreur) => {
        this.flux.delete(tenu);
        if (erreur === undefined) resoudre(); else rejeter(erreur);
      } };
      this.flux.add(tenu);
      signal.addEventListener("abort", () => { tenu.fin(); });
    });
  }

  /** Chaque ouverture suivante du flux du compteur échoue de cette erreur. */
  refuserFlux(erreur: Error): void {
    this.refusFlux = erreur;
  }

  /** Flux du compteur encore ouverts. */
  fluxOuverts(): number {
    return this.flux.size;
  }

  /** Le serveur pousse ce nombre à chaque flux ouvert. */
  pousserNonLus(nombre: number): void {
    this.flux.forEach((tenu) => { tenu.surNombre(nombre); });
  }

  /** Le serveur ferme chaque flux ouvert : normalement, ou sur cette erreur. */
  couperFlux(erreur?: Error): void {
    [...this.flux].forEach((tenu) => { tenu.fin(erreur); });
  }

  canalAvis(): Promise<CanalAvis> {
    const canal = this.donnees.canalAvis ?? CANAL_AVIS;
    const dernier = this.choixCanal.at(-1);
    if (dernier === undefined) return Promise.resolve(canal);
    return Promise.resolve({ ...canal, courriel: dernier.courriel, langue: dernier.langue,
      consentiLe: dernier.courriel ? "2026-12-20T15:00:00Z" : null, retireLe: dernier.courriel ? canal.retireLe : "2026-12-20T15:05:00Z" });
  }

  choisirCanalAvis(choix: ChoixCanalAvis): Promise<void> {
    if (this.donnees.refusCanal !== undefined) return Promise.reject(this.donnees.refusCanal);
    this.choixCanal.push(choix);
    return Promise.resolve();
  }

  plafondCourriels(): Promise<PlafondCourriels> {
    const plafond = this.donnees.plafondCourriels ?? PLAFOND_COURRIELS;
    const dernier = this.plafonds.at(-1);
    return Promise.resolve(dernier === undefined ? plafond : { ...plafond, plafondQuotidien: dernier });
  }

  fixerPlafondCourriels(plafondQuotidien: number): Promise<void> {
    if (this.donnees.refusPlafond !== undefined) return Promise.reject(this.donnees.refusPlafond);
    this.plafonds.push(plafondQuotidien);
    return Promise.resolve();
  }

  denreesAlertes(texte: string): Promise<readonly DenreeAlerte[]> {
    this.recherches.push(texte);
    return Promise.resolve((this.donnees.denrees ?? []).filter((denree) => denree.nom.toLowerCase().includes(texte.toLowerCase())));
  }
}

/** Anomalies de la doublure : filtrées par site, type et état (ouvertes par défaut), paginées. */
export function pageAnomaliesDoublure(donnees: DonneesPilotage, filtres: FiltresAnomalies, page: number, taille: number): PageAnomalies {
  const ouverte = (anomalie: Anomalie) => anomalie.etat === "A_EXAMINER" || anomalie.etat === "PRISE_EN_CHARGE";
  const retenues = (donnees.anomalies ?? []).filter((anomalie) => (filtres.siteId === "" || anomalie.siteId === filtres.siteId)
    && (filtres.type === "" || anomalie.type === filtres.type) && (filtres.etat === "" ? ouverte(anomalie) : anomalie.etat === filtres.etat));
  return { anomalies: retenues.slice((page - 1) * taille, page * taille), page, total: retenues.length,
    totalPages: Math.max(1, Math.ceil(retenues.length / taille)), depuis: filtres.depuis === "" ? "2026-11-21" : filtres.depuis,
    aExaminer: (donnees.anomalies ?? []).filter((anomalie) => anomalie.etat === "A_EXAMINER").length,
    sites: REFERENCES_PILOTAGE.sites, indisponibles: donnees.detecteursIndisponibles ?? [] };
}

/** Alertes de la doublure : filtrées par site, genre et gravité, actives par défaut, paginées. */
export function pageAlertesDoublure(donnees: DonneesPilotage, filtres: FiltresAlertes, page: number, taille: number): PageAlertes {
  const retenues = (donnees.alertes ?? []).filter((alerte) => (filtres.siteId === "" || alerte.siteId === filtres.siteId)
    && (filtres.type === "" || alerte.type === filtres.type) && (filtres.gravite === "" || alerte.gravite === filtres.gravite)
    && (filtres.etat === "" ? alerte.etat !== "TRAITEE" : alerte.etat === filtres.etat));
  return { alertes: retenues.slice((page - 1) * taille, page * taille), page, total: retenues.length,
    totalPages: Math.max(1, Math.ceil(retenues.length / taille)), sites: donnees.sitesAlertes ?? REFERENCES_PILOTAGE.sites,
    indisponibles: donnees.indisponibles ?? [] };
}

/** Refus 400 du serveur, par champ. */
export function refusParChamp(champ: string, code: string): ErreurApi {
  return new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]);
}
