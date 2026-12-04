import { ErreurApi, type ErreurDeChamp } from "../commun/domaine/erreur/ErreursApi";
import type { TarificationGateway } from "../tarification/application/port/TarificationGateway";
import type {
  Contrat, ContratDetail, FiltresListes, LignePrix, ListePrix, ListePrixDetail, NouveauContrat, NouveauPrixConvenu, NouvelleListe,
  PageListe, ParametresTarification, References, ResultatChargement, ResumeQuarantaine, StatutLigne,
} from "../tarification/domaine/modele/Tarification";

const TAILLE = 10;

export const FOURNISSEUR = { id: "f-dn", code: "DISTRIBUTION-NORD", nom: "Distribution Nord" };
export const CAMP = { id: "s-camp", code: "DEMO-CAMP", nom: "Camp de démonstration" };
export const CAFETERIA = { id: "s-caf", code: "DEMO-CAF", nom: "Cafétéria de démonstration" };
export const REFERENCES_TARIFICATION: References = { fournisseurs: [FOURNISSEUR], sites: [CAMP, CAFETERIA], perimetre: "TENANT" };

export const LISTE_APPLIQUEE: ListePrixDetail = { id: "l-1", fournisseurId: FOURNISSEUR.id, enVigueurLe: "2026-11-02",
  finVigueur: "2026-11-29", source: "FICHIER", etat: "APPLIQUEE", nombreLignes: 2, enQuarantaine: 0, enErreur: 0,
  chargeeLe: "2026-11-01T10:00:00Z", version: 0 };
export const LISTE_EN_EXAMEN: ListePrixDetail = { id: "l-2", fournisseurId: FOURNISSEUR.id, enVigueurLe: "2026-11-30", finVigueur: null,
  source: "FICHIER", etat: "EN_EXAMEN", nombreLignes: 2, enQuarantaine: 1, enErreur: 0, chargeeLe: "2026-11-29T10:00:00Z", version: 0 };

export const LIGNE_SUSPECTE: LignePrix = { numero: 2, codeProduit: "DN-44120", prixSaisi: "113,90",
  designation: "Poitrine de poulet désossée", format: "Caisse de 4 × 4,5 kg", ancienPrix: 89.5, prix: 113.9, variation: 27.3,
  statut: "EN_QUARANTAINE", erreurs: [], motif: null };
export const LIGNE_APPLIQUEE: LignePrix = { numero: 3, codeProduit: "DN-20410", prixSaisi: "21,90", designation: "Lait 2 %",
  format: "Caisse de 4 × 4 l", ancienPrix: 21.4, prix: 21.9, variation: 2.3, statut: "APPLIQUEE", erreurs: [], motif: null };

export const CONTRAT: ContratDetail = { id: "c-1", fournisseurId: FOURNISSEUR.id, numero: "CA-2026-014", debut: "2026-01-01",
  fin: "2027-12-31", siteIds: [CAMP.id], nombrePrixConvenus: 1, etat: "EN_VIGUEUR", version: 0,
  prixConvenus: [{ articleId: "a-1", codeProduit: "DN-44120", designation: "Poitrine de poulet désossée", format: "Caisse de 4 × 4,5 kg",
    prix: 88, tolerance: 2 }] };

/** Contenu initial ; `panne` fait échouer listes, lignes, contrats et fiches. */
export interface ContenuTarification {
  readonly listes?: readonly ListePrixDetail[];
  readonly lignes?: Readonly<Record<string, readonly LignePrix[]>>;
  readonly contrats?: readonly ContratDetail[];
  readonly panne?: Error;
}

function page<T>(elements: readonly T[], numero: number): PageListe<T> {
  return { elements: elements.slice((numero - 1) * TAILLE, numero * TAILLE), page: numero,
    totalPages: Math.max(1, Math.ceil(elements.length / TAILLE)), total: elements.length };
}

function refuser(erreurs: readonly ErreurDeChamp[]): void {
  if (erreurs.length > 0) throw new ErreurApi(400, "commun.validation.invalide", erreurs);
}

/** Doublure en mémoire : mêmes refus que l'API (400 par champ, 404, 409 de version ou de ligne déjà examinée). */
export class TarificationMemoire implements TarificationGateway {
  private readonly listes: ListePrixDetail[];
  private readonly lignes: Record<string, LignePrix[]>;
  private readonly contrats: ContratDetail[];
  private parametres: ParametresTarification = { seuilVariation: 25, version: 0 };
  /** Simule l'enregistrement d'une autre personne entre la lecture et l'écriture (ADR 0040). */
  conflit = false;
  /** Références rendues, dont le périmètre de l'utilisateur (VF-03b). */
  references: References = REFERENCES_TARIFICATION;
  /** Fait échouer la lecture des références. */
  panneReferences: Error | undefined;
  /** Résultat du prochain chargement (le contrôle du fichier est celui du serveur). */
  resultat: ResultatChargement = { id: "l-3", etat: "REJETEE", nombreLignes: 3, enQuarantaine: 0, enErreur: 1 };
  readonly charges: NouvelleListe[] = [];
  readonly filtres: FiltresListes[] = [];

  constructor(private readonly contenu: ContenuTarification = {}) {
    this.listes = [...(contenu.listes ?? [LISTE_EN_EXAMEN, LISTE_APPLIQUEE])];
    this.lignes = Object.fromEntries(Object.entries(contenu.lignes ?? { [LISTE_EN_EXAMEN.id]: [LIGNE_SUSPECTE, LIGNE_APPLIQUEE] })
      .map(([id, lignes]) => [id, [...lignes]]));
    this.contrats = [...(contenu.contrats ?? [CONTRAT])];
  }

  lireReferences(): Promise<References> {
    return this.panneReferences === undefined ? Promise.resolve(this.references) : Promise.reject(this.panneReferences);
  }

  lireParametres(): Promise<ParametresTarification> {
    return Promise.resolve(this.parametres);
  }

  remplacerParametres(seuilVariation: string, version: number): Promise<void> {
    return executer(() => {
      this.verifierVersion(version, this.parametres.version);
      const seuil = Number(seuilVariation);
      refuser(Number.isInteger(seuil) && seuil >= 1 && seuil <= 1000 ? []
        : [{ champ: "seuilVariation", code: "tarification.parametres.seuil-invalide" }]);
      this.parametres = { seuilVariation: seuil, version: version + 1 };
    });
  }

  lireResumeQuarantaine(): Promise<ResumeQuarantaine> {
    return Promise.resolve({ lignesEnQuarantaine: this.listes.reduce((total, liste) => total + liste.enQuarantaine, 0),
      listesEnExamen: this.listes.filter((liste) => liste.etat === "EN_EXAMEN").length,
      listesRejetees: this.listes.filter((liste) => liste.etat === "REJETEE").length });
  }

  chargerListe(nouvelle: NouvelleListe): Promise<ResultatChargement> {
    return executer(() => {
      refuser([...(nouvelle.fournisseurId === "" ? [{ champ: "fournisseurId", code: "tarification.liste.fournisseur-inconnu" }] : []),
        ...(nouvelle.enVigueurLe === "" ? [{ champ: "enVigueurLe", code: "tarification.liste.date-hors-bornes" }] : []),
        ...(nouvelle.fichier.size === 0 ? [{ champ: "fichier", code: "integration.fichier.vide" }] : [])]);
      this.charges.push(nouvelle);
      return this.resultat;
    });
  }

  listerListes(filtres: FiltresListes, numero: number): Promise<PageListe<ListePrix>> {
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    this.filtres.push(filtres);
    return Promise.resolve(page(this.listes.filter((liste) => (filtres.fournisseurId === "" || liste.fournisseurId === filtres.fournisseurId)
      && (!filtres.quarantaine || liste.etat !== "APPLIQUEE")), numero));
  }

  lireListe(id: string): Promise<ListePrixDetail> {
    return executer(() => this.liste(id));
  }

  listerLignes(id: string, statut: StatutLigne | "", numero: number): Promise<PageListe<LignePrix>> {
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    return Promise.resolve(page((this.lignes[id] ?? []).filter((ligne) => statut === "" || ligne.statut === statut), numero));
  }

  accepterLigne(id: string, numero: number, version: number): Promise<void> {
    return executer(() => { this.examiner(id, numero, version, { statut: "ACCEPTEE" }); });
  }

  rejeterLigne(id: string, numero: number, motif: string, version: number): Promise<void> {
    return executer(() => {
      refuser(motif.trim().length < 3 ? [{ champ: "motif", code: "tarification.ligne.motif-invalide" }] : []);
      this.examiner(id, numero, version, { statut: "REJETEE", motif });
    });
  }

  listerContrats(fournisseurId: string, numero: number): Promise<PageListe<Contrat>> {
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    return Promise.resolve(page(this.contrats.filter((contrat) => fournisseurId === "" || contrat.fournisseurId === fournisseurId), numero));
  }

  creerContrat(nouveau: NouveauContrat): Promise<string> {
    return executer(() => {
      refuser([...(nouveau.numero.trim() === "" ? [{ champ: "numero", code: "tarification.contrat.numero-invalide" }] : []),
        ...(nouveau.siteIds.length === 0 ? [{ champ: "siteIds", code: "tarification.contrat.sites-requis" }] : [])]);
      if (this.contrats.some((contrat) => contrat.numero === nouveau.numero.toUpperCase())) {
        throw new ErreurApi(409, "tarification.contrat.numero-deja-utilise");
      }
      const id = `c-${String(this.contrats.length + 1)}`;
      this.contrats.push({ id, fournisseurId: nouveau.fournisseurId, numero: nouveau.numero.toUpperCase(), debut: nouveau.debut,
        fin: nouveau.fin, siteIds: nouveau.siteIds, nombrePrixConvenus: 0, etat: "A_VENIR", version: 0, prixConvenus: [] });
      return id;
    });
  }

  lireContrat(id: string): Promise<ContratDetail> {
    return executer(() => this.contrat(id));
  }

  ajouterPrixConvenu(id: string, saisie: NouveauPrixConvenu, version: number): Promise<string> {
    return executer(() => {
      const contrat = this.contrat(id);
      this.verifierVersion(version, contrat.version);
      refuser(saisie.codeProduit.trim() === "" ? [{ champ: "codeProduit", code: "tarification.prix-convenu.article-inconnu" }] : []);
      const ajoute = { articleId: `a-${saisie.codeProduit}`, codeProduit: saisie.codeProduit, designation: saisie.codeProduit,
        format: "", prix: Number(saisie.prix.replace(",", ".")), tolerance: Number(saisie.tolerance.replace(",", ".")) };
      this.contrats[this.contrats.indexOf(contrat)] = { ...contrat, version: version + 1, nombrePrixConvenus: contrat.nombrePrixConvenus + 1,
        prixConvenus: [...contrat.prixConvenus, ajoute] };
      return ajoute.articleId;
    });
  }

  private liste(id: string): ListePrixDetail {
    if (this.contenu.panne !== undefined) throw this.contenu.panne;
    const liste = this.listes.find((candidate) => candidate.id === id);
    if (liste === undefined) throw new ErreurApi(404, "tarification.liste.introuvable");
    return liste;
  }

  private contrat(id: string): ContratDetail {
    if (this.contenu.panne !== undefined) throw this.contenu.panne;
    const contrat = this.contrats.find((candidate) => candidate.id === id);
    if (contrat === undefined) throw new ErreurApi(404, "tarification.contrat.introuvable");
    return contrat;
  }

  private verifierVersion(lue: number, courante: number): void {
    if (this.conflit || lue !== courante) {
      this.conflit = false;
      throw new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Julie Gagnon", modifieLe: "2026-12-04T15:00:00Z" });
    }
  }

  private examiner(id: string, numero: number, version: number, examen: Pick<LignePrix, "statut"> & { motif?: string }): void {
    const liste = this.liste(id);
    this.verifierVersion(version, liste.version);
    const lignes = this.lignes[id] ?? [];
    const rang = lignes.findIndex((ligne) => ligne.numero === numero && ligne.statut === "EN_QUARANTAINE");
    const examinee = lignes[rang];
    if (examinee === undefined) throw new ErreurApi(409, "tarification.ligne.non-en-quarantaine");
    lignes[rang] = { ...examinee, statut: examen.statut, motif: examen.motif ?? null };
    const restantes = lignes.filter((ligne) => ligne.statut === "EN_QUARANTAINE").length;
    this.listes[this.listes.indexOf(liste)] = { ...liste, version: version + 1, enQuarantaine: restantes,
      etat: restantes === 0 ? "APPLIQUEE" : "EN_EXAMEN" };
  }
}

function executer<T>(action: () => T): Promise<T> {
  try {
    return Promise.resolve(action());
  } catch (erreur) {
    return Promise.reject(erreur instanceof Error ? erreur : new Error(String(erreur)));
  }
}
