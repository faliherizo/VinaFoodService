import type { ApprovisionnementGateway } from "../approvisionnement/application/port/ApprovisionnementGateway";
import type {
  Acte, Canal, ChangementAvenant, Commande, CommandeResume, FiltresCommandes, Fournisseur, PageListe, Preparation, SaisieAvenant, Site,
  Unite,
} from "../approvisionnement/domaine/modele/Commande";
import type {
  ArticleReception, BonLivraison, EcartLivraison, EtatReception, FiltresReceptions, LieuStockage, MotifRetour, Reception, ReceptionResume,
  SaisieConstat, SaisieSubstitution, Substitut, Substitution,
} from "../approvisionnement/domaine/modele/Reception";
import { estModifiable } from "../approvisionnement/domaine/regle/commandes";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";

const INVALIDE = "commun.validation.invalide";
const TRANSITION_INVALIDE = "approvisionnement.commande.transition-invalide";
const RECEPTION_COMMENCEE = "approvisionnement.commande.reception-commencee";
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
  /** Lieux de stockage du site et substituts du fournisseur (VF-91). */
  readonly lieux?: readonly LieuStockage[];
  readonly substituts?: readonly Substitut[];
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

/** État de la liste : celui de la réception courante, ou l'état de son reliquat une fois attestée (VF-91). */
function etatListe(reception: Reception | undefined): EtatReception {
  if (reception === undefined) return "A_RECEVOIR";
  if (reception.etat === "ATTESTEE" && reception.reliquat === "ATTENDU") return "RELIQUAT_ATTENDU";
  if (reception.etat === "ATTESTEE" && reception.reliquat === "SOLDE") return "RELIQUAT_SOLDE";
  return reception.etat;
}

export class ApprovisionnementMemoire implements ApprovisionnementGateway {
  private readonly commandes = new Map<string, Commande>();
  private readonly photos = new Map<string, Blob>();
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
      && (filtres.statut === "" || commande.statut === filtres.statut));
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
      return { ...commande, etat: "A_VALIDER", statut: "A_VALIDER", soumission: this.acte(), commentaire: null };
    });
  }

  validerCommande(id: string, version: number): Promise<void> {
    return this.modifier(id, version, (commande) => {
      if (commande.etat !== "A_VALIDER") throw new ErreurApi(409, "approvisionnement.commande.transition-invalide");
      if (commande.soumission?.par === this.contenu.auteur) {
        throw new ErreurApi(409, "approvisionnement.commande.validation-par-l-auteur");
      }
      return { ...commande, etat: "ENVOYEE", statut: "ENVOYEE", decision: this.acte(), envoyeeLe: this.acte().le };
    });
  }

  retournerCommande(id: string, commentaire: string, version: number): Promise<void> {
    return this.modifier(id, version, (commande) => {
      if (commentaire.trim() === "") {
        throw new ErreurApi(400, INVALIDE, [{ champ: "commentaire", code: "approvisionnement.commande.commentaire-invalide" }]);
      }
      if (commande.etat !== "A_VALIDER") throw new ErreurApi(409, "approvisionnement.commande.transition-invalide");
      return { ...commande, etat: "BROUILLON", statut: "BROUILLON", decision: this.acte(), commentaire };
    });
  }

  confirmerCommande(id: string, version: number): Promise<void> {
    return this.modifier(id, version, (commande) => {
      if (commande.etat !== "ENVOYEE") throw new ErreurApi(409, TRANSITION_INVALIDE);
      return { ...commande, etat: "CONFIRMEE", statut: "CONFIRMEE", echecsEnvoi: [],
        confirmation: { origine: "INTERNE", ...this.acte() } };
    });
  }

  annulerCommande(id: string, motif: string, version: number): Promise<void> {
    return this.modifier(id, version, (commande) => {
      if (motif.trim() === "") {
        throw new ErreurApi(400, INVALIDE, [{ champ: "motif", code: "approvisionnement.commande.motif-annulation-invalide" }]);
      }
      if (commande.etat === "ANNULEE") throw new ErreurApi(409, TRANSITION_INVALIDE);
      if (this.receptions.has(id)) throw new ErreurApi(409, RECEPTION_COMMENCEE);
      return { ...commande, etat: "ANNULEE", statut: "ANNULEE", echecsEnvoi: [], annulation: { motif, ...this.acte() } };
    });
  }

  /** Mêmes refus que l'API (VF-92) : état, réception commencée, motif, lignes inconnues, aucun changement, commande vidée. */
  etablirAvenant(id: string, saisie: SaisieAvenant, version: number): Promise<number> {
    const numero = (this.commandes.get(id)?.avenant ?? 0) + 1;
    return this.modifier(id, version, (commande) => {
      if (commande.etat !== "ENVOYEE" && commande.etat !== "CONFIRMEE") throw new ErreurApi(409, TRANSITION_INVALIDE);
      if (this.receptions.has(id)) throw new ErreurApi(409, RECEPTION_COMMENCEE);
      if (saisie.motif.trim() === "") {
        throw new ErreurApi(400, INVALIDE, [{ champ: "motif", code: "approvisionnement.avenant.motif-invalide" }]);
      }
      const changements = this.changements(commande, saisie);
      const lignes = commande.lignesCommandees.map((ligne) => {
        const nouvelle = saisie.lignes.find((demandee) => demandee.denreeId === ligne.denreeId);
        return nouvelle === undefined ? ligne : { ...ligne, quantite: nouvelle.quantite, montant: montant(nouvelle.quantite, ligne.prix) };
      });
      if (lignes.every((ligne) => ligne.quantite === 0)) throw new ErreurApi(409, "approvisionnement.commande.vide");
      return { ...commande, etat: "ENVOYEE", statut: "ENVOYEE", avenant: numero, confirmation: null, echecsEnvoi: [],
        lignesCommandees: lignes, montant: lignes.reduce((total, ligne) => total + ligne.montant, 0),
        avenants: [{ numero, motif: saisie.motif, ...this.acte(), lignes: changements }, ...commande.avenants] };
    }).then(() => numero);
  }

  renvoyerBon(id: string, version: number): Promise<void> {
    return this.modifier(id, version, (commande) => {
      if (commande.echecsEnvoi.length === 0) throw new ErreurApi(409, "approvisionnement.commande.envoi-non-en-echec");
      return { ...commande, echecsEnvoi: [], statut: commande.etat === "CONFIRMEE" ? "CONFIRMEE" : "ENVOYEE" };
    });
  }

  telechargerBon(id: string, langue: string): Promise<FichierTelecharge> {
    const commande = this.commandes.get(id);
    if (commande?.etat !== "ENVOYEE" && commande?.etat !== "CONFIRMEE") return Promise.reject(new ErreurApi(409, "approvisionnement.commande.bon-indisponible"));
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
      .map((commande): ReceptionResume => ({ commande, etat: etatListe(this.receptions.get(commande.id)) }));
    return Promise.resolve({ elements: retenues.slice((page - 1) * TAILLE, page * TAILLE), page,
      totalPages: Math.ceil(retenues.length / TAILLE) });
  }

  listerMotifsRetour(): Promise<readonly MotifRetour[]> {
    return Promise.resolve(this.contenu.motifsRetour ?? []);
  }

  lireReception(commandeId: string): Promise<Reception> {
    const commande = this.commandes.get(commandeId);
    if (commande?.etat !== "ENVOYEE") return Promise.reject(new ErreurApi(404, RECEPTION_INTROUVABLE));
    return Promise.resolve(this.receptions.get(commandeId) ?? { commande, etat: "A_RECEVOIR", version: 0, rang: 1, reliquat: "AUCUN",
      soldeReliquat: null, livraisonsPrecedentes: [], numeroBonLivraison: null,
      livreeLe: null, commencee: null, attestee: null, montantRetours: 0, remboursement: null, avis: null,
      articles: commande.lignesCommandees.filter((ligne) => ligne.quantite > 0).map((ligne): ArticleReception => ({
        denreeId: ligne.denreeId, denree: ligne.denree, uniteId: ligne.uniteId, codeProduit: ligne.codeProduit, format: ligne.format,
        facteur: ligne.facteur, commandee: ligne.quantite, commandeeInitiale: ligne.quantite, prix: ligne.prix, restante: null,
        constat: null, photos: [] })) });
  }

  async commencerReception(commandeId: string, bon: BonLivraison): Promise<void> {
    const erreurs = [
      ...(bon.numeroBonLivraison.trim() === "" ? [{ champ: "numeroBonLivraison", code: "approvisionnement.reception.bon-livraison-invalide" }] : []),
      ...(bon.livreeLe === "" ? [{ champ: "livreeLe", code: "approvisionnement.reception.livraison-invalide" }] : []),
    ];
    if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
    const courante = this.receptions.get(commandeId);
    if (courante !== undefined && etatListe(courante) === "RELIQUAT_ATTENDU") {
      this.receptions.set(commandeId, this.suivante(courante, bon));
      return;
    }
    if (courante !== undefined) throw new ErreurApi(409, "approvisionnement.reception.deja-commencee");
    const reception = await this.lireReception(commandeId);
    this.receptions.set(commandeId, { ...reception, etat: "EN_COURS", numeroBonLivraison: bon.numeroBonLivraison.trim(),
      livreeLe: bon.livreeLe, commencee: this.acte() });
  }

  constaterArticle(commandeId: string, denreeId: string, saisie: SaisieConstat, version: number): Promise<void> {
    return this.modifierReception(commandeId, version, (reception) => {
      const livree = this.livreeValidee(saisie);
      const retournee = saisie.estConforme ? 0 : saisie.quantiteRetournee ?? 0;
      this.validerRetourEtLieu(saisie, livree, retournee);
      const articles = reception.articles.map((article) => (article.denreeId !== denreeId ? article : { ...article,
        restante: Math.max(0, article.commandee - livree), constat: {
          quantiteLivree: livree, quantiteRetournee: retournee, quantiteAcceptee: livree - retournee,
          motifRetourId: saisie.estConforme ? null : saisie.motifRetourId,
          substitution: saisie.substitution === null ? null : this.substitution(saisie.substitution, article),
          peremptionLe: saisie.peremptionLe === "" ? null : saisie.peremptionLe, numeroLot: lotSaisi(saisie.numeroLot),
          lieuStockageId: saisie.lieuStockageId === "" ? null : saisie.lieuStockageId,
          ecart: ecart(article.commandee, livree), saisie: this.acte() } }));
      if (articles.every((article) => article.denreeId !== denreeId)) {
        throw new ErreurApi(404, "approvisionnement.commande.ligne-introuvable");
      }
      return { ...reception, articles, montantRetours: articles.reduce((total, article) => total
        + montant(article.constat?.quantiteRetournee ?? 0, article.constat?.substitution?.prix ?? article.prix), 0) };
    });
  }

  /** Quantité livrée, lot du fournisseur et lieu connu : refusés comme le serveur. */
  private livreeValidee(saisie: SaisieConstat): number {
    if (saisie.quantiteLivree === null) {
      throw new ErreurApi(400, INVALIDE, [{ champ: "quantiteLivree", code: "approvisionnement.reception.quantite-invalide" }]);
    }
    if (!/^([A-Za-z0-9][A-Za-z0-9 ._/-]{0,39})?$/.test(saisie.numeroLot.trim())) {
      throw new ErreurApi(400, INVALIDE, [{ champ: "numeroLot", code: "approvisionnement.reception.lot-invalide" }]);
    }
    if (saisie.lieuStockageId !== "" && !(this.contenu.lieux ?? []).some((lieu) => lieu.id === saisie.lieuStockageId)) {
      throw new ErreurApi(400, INVALIDE, [{ champ: "lieuStockageId", code: "approvisionnement.reception.lieu-inconnu" }]);
    }
    return saisie.quantiteLivree;
  }

  /** Motif d'une non-conformité, retour au plus égal au livré, lieu seulement pour un lot identifiable (péremption ou lot). */
  private validerRetourEtLieu(saisie: SaisieConstat, livree: number, retournee: number): void {
    if (!saisie.estConforme && saisie.motifRetourId === "") {
      throw new ErreurApi(400, INVALIDE, [{ champ: "motifRetourId", code: "approvisionnement.reception.motif-requis" }]);
    }
    if (saisie.lieuStockageId !== "" && saisie.peremptionLe === "" && saisie.numeroLot === "") {
      throw new ErreurApi(400, INVALIDE, [{ champ: "lieuStockageId", code: "approvisionnement.reception.lieu-sans-lot" }]);
    }
    if (retournee > livree) {
      throw new ErreurApi(400, INVALIDE, [{ champ: "quantiteRetournee", code: "approvisionnement.reception.retour-superieur" }]);
    }
  }

  attesterReception(commandeId: string, version: number, reliquatAttendu: boolean): Promise<void> {
    return this.modifierReception(commandeId, version, (reception) => {
      if (reception.articles.some((article) => article.constat === null)) {
        throw new ErreurApi(409, "approvisionnement.reception.articles-a-constater");
      }
      const resteAttendu = reception.articles.some((article) => (article.restante ?? 0) > 0);
      if (reliquatAttendu && !resteAttendu) throw new ErreurApi(409, "approvisionnement.reception.sans-reliquat");
      const retours = reception.articles.filter((article) => (article.constat?.quantiteRetournee ?? 0) > 0).map((article) => {
        const quantite = article.constat?.quantiteRetournee ?? 0;
        const prix = article.constat?.substitution?.prix ?? article.prix;
        return { denreeId: article.denreeId, denree: article.denree, motifRetourId: article.constat?.motifRetourId ?? "", quantite, prix,
          montant: montant(quantite, prix) };
      });
      return { ...reception, etat: "ATTESTEE", reliquat: reliquatAttendu ? "ATTENDU" : "AUCUN", attestee: this.acte(), avis: null,
        remboursement: retours.length === 0 ? null
        : { numero: reception.commande.numero.replace(/^C/, "R"), montant: reception.montantRetours, emiseLe: this.acte().le, retours } };
    });
  }

  solderReliquat(commandeId: string, motif: string, version: number): Promise<void> {
    const reception = this.receptions.get(commandeId);
    if (reception === undefined) return Promise.reject(new ErreurApi(404, RECEPTION_INTROUVABLE));
    if (reception.version !== version) {
      return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], CONFLIT));
    }
    if (etatListe(reception) !== "RELIQUAT_ATTENDU") return Promise.reject(new ErreurApi(409, "approvisionnement.reception.aucun-reliquat"));
    if (motif.trim() === "") {
      return Promise.reject(new ErreurApi(400, INVALIDE, [{ champ: "motif", code: "approvisionnement.reception.motif-solde-invalide" }]));
    }
    const acte = this.acte();
    this.receptions.set(commandeId, { ...reception, reliquat: "SOLDE", soldeReliquat: { motif: motif.trim(), par: acte.par, le: acte.le },
      version: version + 1 });
    return Promise.resolve();
  }

  joindrePhotoConstat(commandeId: string, denreeId: string, fichier: Blob): Promise<void> {
    const reception = this.receptions.get(commandeId);
    const article = reception?.articles.find((candidat) => candidat.denreeId === denreeId);
    if (reception === undefined || article === undefined) return Promise.reject(new ErreurApi(404, RECEPTION_INTROUVABLE));
    if (reception.etat !== "EN_COURS") return Promise.reject(new ErreurApi(409, "approvisionnement.reception.attestee"));
    if ((article.constat?.quantiteRetournee ?? 0) === 0) {
      return Promise.reject(new ErreurApi(409, "approvisionnement.reception.photo-sans-non-conformite"));
    }
    if (fichier.size === 0) {
      return Promise.reject(new ErreurApi(400, INVALIDE, [{ champ: "photo", code: "approvisionnement.reception.photo-format-invalide" }]));
    }
    const id = `ph-${String(this.photos.size + 1)}`;
    this.photos.set(id, fichier);
    const photo = { id, typeMedia: fichier.type, taille: fichier.size, deposeeLe: this.acte().le };
    this.receptions.set(commandeId, { ...reception, articles: reception.articles.map((candidat) => (candidat.denreeId === denreeId
      ? { ...candidat, photos: [...candidat.photos, photo] } : candidat)) });
    return Promise.resolve();
  }

  lirePhotoConstat(_commandeId: string, photoId: string): Promise<Blob> {
    const photo = this.photos.get(photoId);
    return photo === undefined ? Promise.reject(new ErreurApi(404, "approvisionnement.reception.photo-introuvable")) : Promise.resolve(photo);
  }

  listerLieuxReception(): Promise<readonly LieuStockage[]> {
    return Promise.resolve(this.contenu.lieux ?? []);
  }

  rechercherSubstituts(_commandeId: string, recherche: string): Promise<readonly Substitut[]> {
    const texte = recherche.trim().toLocaleLowerCase("fr-CA");
    return Promise.resolve((this.contenu.substituts ?? []).filter((substitut) => substitut.denree.toLocaleLowerCase("fr-CA").includes(texte)));
  }

  /** Substitution relue : l'article choisi du fournisseur, figé, et l'écart de prix avec l'article commandé. */
  private substitution(saisie: SaisieSubstitution, article: ArticleReception): Substitution {
    const choisi = saisie.produit;
    const substitut = choisi === null ? undefined : (this.contenu.substituts ?? []).find((offre) => offre.articleId === choisi.articleId);
    if (choisi !== null && substitut === undefined) {
      throw new ErreurApi(400, INVALIDE, [{ champ: "substitution.articleId", code: "approvisionnement.reception.substitut-inconnu" }]);
    }
    if (substitut === undefined) return { description: saisie.description, prix: saisie.prix, estAcceptee: saisie.estAcceptee, produit: null, ecart: null };
    const prix = saisie.prix ?? substitut.prix;
    return { description: saisie.description.trim() === "" ? `${substitut.denree} — ${substitut.format}` : saisie.description,
      prix: saisie.prix, estAcceptee: saisie.estAcceptee,
      produit: { denreeId: substitut.denreeId, denree: substitut.denree, articleId: substitut.articleId, codeProduit: substitut.codeProduit,
        format: substitut.format, facteur: substitut.facteur, uniteId: substitut.uniteId, prixConvenu: substitut.prix },
      ecart: { prixCommande: article.prix, prixSubstitut: prix, ecartPrix: montant(1, prix - article.prix), facteurCommande: article.facteur,
        facteurSubstitut: substitut.facteur, prixUnitaireCommande: article.prix / article.facteur, prixUnitaireSubstitut: prix / substitut.facteur } };
  }

  /** Réception suivante : les seuls articles restants, aux quantités restantes ; la précédente rejoint les livraisons précédentes. */
  private suivante(precedente: Reception, bon: BonLivraison): Reception {
    return { ...precedente, etat: "EN_COURS", version: 0, rang: precedente.rang + 1, reliquat: "AUCUN", attestee: null, remboursement: null,
      montantRetours: 0, numeroBonLivraison: bon.numeroBonLivraison.trim(), livreeLe: bon.livreeLe, commencee: this.acte(),
      livraisonsPrecedentes: [...precedente.livraisonsPrecedentes, { rang: precedente.rang,
        numeroBonLivraison: precedente.numeroBonLivraison ?? "", livreeLe: precedente.livreeLe ?? "", attestee: precedente.attestee }],
      articles: precedente.articles.filter((article) => (article.restante ?? 0) > 0)
        .map((article) => ({ ...article, commandee: article.restante ?? 0, restante: null, constat: null, photos: [] })) };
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

  private changements(commande: Commande, saisie: SaisieAvenant): ChangementAvenant[] {
    const inconnue = saisie.lignes.some((demandee) => !commande.lignesCommandees.some((ligne) => ligne.denreeId === demandee.denreeId));
    if (inconnue) throw new ErreurApi(400, INVALIDE, [{ champ: "lignes", code: "approvisionnement.avenant.ligne-inconnue" }]);
    const changements = commande.lignesCommandees.flatMap((ligne) => {
      const nouvelle = saisie.lignes.find((demandee) => demandee.denreeId === ligne.denreeId);
      return nouvelle === undefined || nouvelle.quantite === ligne.quantite ? []
        : [{ denreeId: ligne.denreeId, denree: ligne.denree, avant: ligne.quantite, apres: nouvelle.quantite }];
    });
    if (changements.length === 0) {
      throw new ErreurApi(400, INVALIDE, [{ champ: "lignes", code: "approvisionnement.avenant.sans-changement" }]);
    }
    return changements;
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
