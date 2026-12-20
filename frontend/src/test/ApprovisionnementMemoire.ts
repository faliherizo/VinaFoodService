import type { ApprovisionnementGateway } from "../approvisionnement/application/port/ApprovisionnementGateway";
import type {
  Acte, Canal, Commande, CommandeResume, FiltresCommandes, Fournisseur, PageListe, Preparation, Site, Unite,
} from "../approvisionnement/domaine/modele/Commande";
import type {
  ArticleReception, BonLivraison, EcartLivraison, FiltresReceptions, MotifRetour, Reception, ReceptionResume, SaisieConstat,
} from "../approvisionnement/domaine/modele/Reception";
import { estModifiable } from "../approvisionnement/domaine/regle/commandes";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";

const INVALIDE = "commun.validation.invalide";
const TAILLE = 20;
const CONFLIT = { auteur: "Camille Roy", modifieLe: "2026-12-05T15:30:00Z" };

/**
 * Contenu de la doublure : `auteur` est le sujet de la personne connectée (la validation par l'auteur de la soumission est
 * refusée) ; `preparee` est la commande créée par une préparation réussie ; `panne` fait échouer la liste.
 */
export interface ContenuApprovisionnement {
  readonly sites?: readonly Site[];
  readonly unites?: readonly Unite[];
  readonly fournisseurs?: readonly Fournisseur[];
  readonly commandes?: readonly Commande[];
  readonly preparee?: Commande;
  readonly canaux?: Readonly<Record<string, Canal>>;
  readonly auteur?: string;
  readonly panne?: Error;
  /** Réceptions commencées, par commande (VF-10) ; une commande envoyée sans réception est « à recevoir ». */
  readonly receptions?: readonly Reception[];
  readonly motifsRetour?: readonly MotifRetour[];
}

const RECEPTION_INTROUVABLE = "approvisionnement.reception.introuvable";

function ecart(commandee: number, livree: number): EcartLivraison {
  if (livree === commandee) return "EXACT";
  return livree < commandee ? "MANQUANT" : "EN_TROP";
}

function montant(quantite: number, prix: number): number {
  return Math.round(quantite * prix * 100) / 100;
}

/** Doublure en mémoire : mêmes refus que l'API (400 par champ, 404, 409 sur une version dépassée ou un état refusé). */
/** Numéro de lot du fournisseur conservé comme au serveur : sans ses espaces de bord, `null` s'il est vide (VF-55). */
function lotSaisi(texte: string): string | null {
  return texte.trim() === "" ? null : texte.trim();
}

export class ApprovisionnementMemoire implements ApprovisionnementGateway {
  private readonly commandes = new Map<string, Commande>();
  private readonly canaux = new Map<string, Canal>();
  private readonly receptions = new Map<string, Reception>();
  /** Langues des bons téléchargés, dans l'ordre. */
  readonly bons: string[] = [];

  constructor(private readonly contenu: ContenuApprovisionnement = {}) {
    for (const commande of contenu.commandes ?? []) this.commandes.set(commande.id, commande);
    for (const [fournisseur, canal] of Object.entries(contenu.canaux ?? {})) this.canaux.set(fournisseur, canal);
    for (const reception of contenu.receptions ?? []) this.receptions.set(reception.commande.id, reception);
  }

  listerSites(): Promise<readonly Site[]> {
    return Promise.resolve(this.contenu.sites ?? []);
  }

  listerUnites(): Promise<readonly Unite[]> {
    return Promise.resolve(this.contenu.unites ?? []);
  }

  listerFournisseurs(): Promise<readonly Fournisseur[]> {
    return Promise.resolve(this.contenu.fournisseurs ?? []);
  }

  listerCommandes(filtres: FiltresCommandes, page: number): Promise<PageListe<CommandeResume>> {
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    const retenues = [...this.commandes.values()].filter((commande) =>
      (filtres.siteId === "" || commande.siteId === filtres.siteId)
      && (filtres.fournisseurId === "" || commande.fournisseurId === filtres.fournisseurId)
      && (filtres.etat === "" || commande.etat === filtres.etat));
    return Promise.resolve({ elements: retenues.slice((page - 1) * TAILLE, page * TAILLE), page,
      totalPages: Math.ceil(retenues.length / TAILLE) });
  }

  preparerCommande(preparation: Preparation): Promise<string> {
    const erreurs = [
      ...(preparation.siteId === "" ? [{ champ: "siteId", code: "approvisionnement.commande.site-requis" }] : []),
      ...(preparation.fournisseurId === "" ? [{ champ: "fournisseurId", code: "approvisionnement.commande.fournisseur-requis" }] : []),
      ...(preparation.livraisonLe === "" ? [{ champ: "livraisonLe", code: "approvisionnement.commande.livraison-invalide" }] : []),
    ];
    if (erreurs.length > 0) return Promise.reject(new ErreurApi(400, INVALIDE, erreurs));
    const preparee = this.contenu.preparee;
    if (preparee === undefined) return Promise.reject(new ErreurApi(422, "approvisionnement.commande.aucune-ligne"));
    this.commandes.set(preparee.id, preparee);
    return Promise.resolve(preparee.id);
  }

  lireCommande(id: string): Promise<Commande> {
    const commande = this.commandes.get(id);
    return commande === undefined ? Promise.reject(new ErreurApi(404, "approvisionnement.commande.introuvable"))
      : Promise.resolve(commande);
  }

  modifierQuantite(id: string, denreeId: string, quantite: number, version: number): Promise<void> {
    return this.modifier(id, version, (commande) => {
      if (!estModifiable(commande.etat)) throw new ErreurApi(409, "approvisionnement.commande.non-modifiable");
      const lignes = commande.lignesCommandees.map((ligne) => (ligne.denreeId === denreeId
        ? { ...ligne, quantite, montant: Math.round(quantite * ligne.prix * 100) / 100 } : ligne));
      return { ...commande, lignesCommandees: lignes, montant: lignes.reduce((total, ligne) => total + ligne.montant, 0) };
    });
  }

  soumettreCommande(id: string, version: number): Promise<void> {
    return this.modifier(id, version, (commande) => {
      if (commande.etat !== "BROUILLON") throw new ErreurApi(409, "approvisionnement.commande.transition-invalide");
      return { ...commande, etat: "A_VALIDER", soumission: this.acte(), commentaire: null };
    });
  }

  validerCommande(id: string, version: number): Promise<void> {
    return this.modifier(id, version, (commande) => {
      if (commande.etat !== "A_VALIDER") throw new ErreurApi(409, "approvisionnement.commande.transition-invalide");
      if (commande.soumission?.par === this.contenu.auteur) {
        throw new ErreurApi(409, "approvisionnement.commande.validation-par-l-auteur");
      }
      return { ...commande, etat: "ENVOYEE", decision: this.acte(), envoyeeLe: this.acte().le };
    });
  }

  retournerCommande(id: string, commentaire: string, version: number): Promise<void> {
    return this.modifier(id, version, (commande) => {
      if (commentaire.trim() === "") {
        throw new ErreurApi(400, INVALIDE, [{ champ: "commentaire", code: "approvisionnement.commande.commentaire-invalide" }]);
      }
      if (commande.etat !== "A_VALIDER") throw new ErreurApi(409, "approvisionnement.commande.transition-invalide");
      return { ...commande, etat: "BROUILLON", decision: this.acte(), commentaire };
    });
  }

  telechargerBon(id: string, langue: string): Promise<FichierTelecharge> {
    const commande = this.commandes.get(id);
    if (commande?.etat !== "ENVOYEE") return Promise.reject(new ErreurApi(409, "approvisionnement.commande.bon-indisponible"));
    this.bons.push(langue);
    return Promise.resolve({ nom: `${commande.numero}.pdf`, contenu: new Blob(["%PDF"], { type: "application/pdf" }) });
  }

  lireCanal(fournisseurId: string): Promise<Canal> {
    return Promise.resolve(this.canaux.get(fournisseurId) ?? { courriel: "", version: 0 });
  }

  reglerCanal(fournisseurId: string, courriel: string, version: number): Promise<void> {
    const courant = this.canaux.get(fournisseurId) ?? { courriel: "", version: 0 };
    if (courant.version !== version) return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], CONFLIT));
    if (courriel !== "" && !/^[^\s@]+@[^\s@]+\.[A-Za-z]{2,}$/.test(courriel)) {
      return Promise.reject(new ErreurApi(400, INVALIDE, [{ champ: "courriel", code: "approvisionnement.canal.courriel-invalide" }]));
    }
    this.canaux.set(fournisseurId, { courriel, version: version + 1 });
    return Promise.resolve();
  }

  listerReceptions(filtres: FiltresReceptions, page: number): Promise<PageListe<ReceptionResume>> {
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    const retenues = [...this.commandes.values()].filter((commande) => commande.etat === "ENVOYEE"
      && (filtres.siteId === "" || commande.siteId === filtres.siteId)
      && (filtres.fournisseurId === "" || commande.fournisseurId === filtres.fournisseurId))
      .map((commande): ReceptionResume => ({ commande, etat: this.receptions.get(commande.id)?.etat ?? "A_RECEVOIR" }));
    return Promise.resolve({ elements: retenues.slice((page - 1) * TAILLE, page * TAILLE), page,
      totalPages: Math.ceil(retenues.length / TAILLE) });
  }

  listerMotifsRetour(): Promise<readonly MotifRetour[]> {
    return Promise.resolve(this.contenu.motifsRetour ?? []);
  }

  lireReception(commandeId: string): Promise<Reception> {
    const commande = this.commandes.get(commandeId);
    if (commande?.etat !== "ENVOYEE") return Promise.reject(new ErreurApi(404, RECEPTION_INTROUVABLE));
    return Promise.resolve(this.receptions.get(commandeId) ?? { commande, etat: "A_RECEVOIR", version: 0, numeroBonLivraison: null,
      livreeLe: null, commencee: null, attestee: null, montantRetours: 0, remboursement: null, avis: null,
      articles: commande.lignesCommandees.filter((ligne) => ligne.quantite > 0).map((ligne): ArticleReception => ({
        denreeId: ligne.denreeId, denree: ligne.denree, uniteId: ligne.uniteId, codeProduit: ligne.codeProduit, format: ligne.format,
        facteur: ligne.facteur, commandee: ligne.quantite, prix: ligne.prix, constat: null })) });
  }

  async commencerReception(commandeId: string, bon: BonLivraison): Promise<void> {
    const erreurs = [
      ...(bon.numeroBonLivraison.trim() === "" ? [{ champ: "numeroBonLivraison", code: "approvisionnement.reception.bon-livraison-invalide" }] : []),
      ...(bon.livreeLe === "" ? [{ champ: "livreeLe", code: "approvisionnement.reception.livraison-invalide" }] : []),
    ];
    if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
    if (this.receptions.has(commandeId)) throw new ErreurApi(409, "approvisionnement.reception.deja-commencee");
    const reception = await this.lireReception(commandeId);
    this.receptions.set(commandeId, { ...reception, etat: "EN_COURS", numeroBonLivraison: bon.numeroBonLivraison.trim(),
      livreeLe: bon.livreeLe, commencee: this.acte() });
  }

  constaterArticle(commandeId: string, denreeId: string, saisie: SaisieConstat, version: number): Promise<void> {
    return this.modifierReception(commandeId, version, (reception) => {
      if (saisie.quantiteLivree === null) {
        throw new ErreurApi(400, INVALIDE, [{ champ: "quantiteLivree", code: "approvisionnement.reception.quantite-invalide" }]);
      }
      if (!/^([A-Za-z0-9][A-Za-z0-9 ._/-]{0,39})?$/.test(saisie.numeroLot.trim())) {
        throw new ErreurApi(400, INVALIDE, [{ champ: "numeroLot", code: "approvisionnement.reception.lot-invalide" }]);
      }
      if (!saisie.estConforme && saisie.motifRetourId === "") {
        throw new ErreurApi(400, INVALIDE, [{ champ: "motifRetourId", code: "approvisionnement.reception.motif-requis" }]);
      }
      const retournee = saisie.estConforme ? 0 : saisie.quantiteRetournee ?? 0;
      if (retournee > saisie.quantiteLivree) {
        throw new ErreurApi(400, INVALIDE, [{ champ: "quantiteRetournee", code: "approvisionnement.reception.retour-superieur" }]);
      }
      const livree = saisie.quantiteLivree;
      const articles = reception.articles.map((article) => (article.denreeId !== denreeId ? article : { ...article, constat: {
        quantiteLivree: livree, quantiteRetournee: retournee, quantiteAcceptee: livree - retournee,
        motifRetourId: saisie.estConforme ? null : saisie.motifRetourId, substitution: saisie.substitution,
        peremptionLe: saisie.peremptionLe === "" ? null : saisie.peremptionLe, numeroLot: lotSaisi(saisie.numeroLot),
        ecart: ecart(article.commandee, livree), saisie: this.acte() } }));
      if (articles.every((article) => article.denreeId !== denreeId)) {
        throw new ErreurApi(404, "approvisionnement.commande.ligne-introuvable");
      }
      return { ...reception, articles, montantRetours: articles.reduce((total, article) => total
        + montant(article.constat?.quantiteRetournee ?? 0, article.constat?.substitution?.prix ?? article.prix), 0) };
    });
  }

  attesterReception(commandeId: string, version: number): Promise<void> {
    return this.modifierReception(commandeId, version, (reception) => {
      if (reception.articles.some((article) => article.constat === null)) {
        throw new ErreurApi(409, "approvisionnement.reception.articles-a-constater");
      }
      const retours = reception.articles.filter((article) => (article.constat?.quantiteRetournee ?? 0) > 0).map((article) => {
        const quantite = article.constat?.quantiteRetournee ?? 0;
        const prix = article.constat?.substitution?.prix ?? article.prix;
        return { denreeId: article.denreeId, denree: article.denree, motifRetourId: article.constat?.motifRetourId ?? "", quantite, prix,
          montant: montant(quantite, prix) };
      });
      return { ...reception, etat: "ATTESTEE", attestee: this.acte(), avis: null, remboursement: retours.length === 0 ? null
        : { numero: reception.commande.numero.replace(/^C/, "R"), montant: reception.montantRetours, emiseLe: this.acte().le, retours } };
    });
  }

  private modifierReception(commandeId: string, version: number, action: (reception: Reception) => Reception): Promise<void> {
    const reception = this.receptions.get(commandeId);
    if (reception === undefined) return Promise.reject(new ErreurApi(404, RECEPTION_INTROUVABLE));
    if (reception.version !== version) {
      return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], CONFLIT));
    }
    if (reception.etat !== "EN_COURS") return Promise.reject(new ErreurApi(409, "approvisionnement.reception.attestee"));
    try {
      this.receptions.set(commandeId, { ...action(reception), version: version + 1 });
      return Promise.resolve();
    } catch (erreur) {
      return Promise.reject(erreur instanceof Error ? erreur : new Error(String(erreur)));
    }
  }

  private acte(): Acte {
    return { par: this.contenu.auteur ?? "moi", le: "2026-12-05T16:00:00Z" };
  }

  private modifier(id: string, version: number, transition: (commande: Commande) => Commande): Promise<void> {
    const commande = this.commandes.get(id);
    if (commande === undefined) return Promise.reject(new ErreurApi(404, "approvisionnement.commande.introuvable"));
    if (commande.version !== version) {
      return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], CONFLIT));
    }
    try {
      this.commandes.set(id, { ...transition(commande), version: version + 1 });
      return Promise.resolve();
    } catch (erreur) {
      return Promise.reject(erreur instanceof Error ? erreur : new Error(String(erreur)));
    }
  }
}
