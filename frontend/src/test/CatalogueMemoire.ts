import { ErreurApi, type ErreurDeChamp } from "../commun/domaine/erreur/ErreursApi";
import type { CatalogueGateway } from "../catalogue/application/port/CatalogueGateway";
import type {
  Denree, DenreeResume, FiltresCatalogue, ModificationDenree, NouvelArticle, NouvelleDenree, PageListe, References, SaisieConversion,
  SaisieValeursNutritives,
} from "../catalogue/domaine/modele/Denree";

const INVALIDE = "commun.validation.invalide";
const TAILLE = 10;
const AUCUNE_REFERENCE: References = { categories: [], unites: [], allergenes: [], fournisseurs: [] };

/** Contenu initial ; `panne` fait échouer la liste et la fiche ; `conflit` : la prochaine écriture rencontre une version dépassée. */
export interface ContenuCatalogue {
  readonly references?: References;
  readonly panne?: Error;
  /** Fait échouer la lecture des références. */
  readonly panneReferences?: Error;
}

/** Doublure en mémoire : mêmes refus que l'API (400 par champ, 404, 409 code, version dépassée ou denrée retirée). */
export class CatalogueMemoire implements CatalogueGateway {
  private readonly denrees: Denree[];
  private compteur = 0;
  /** Simule l'enregistrement d'une autre personne entre la lecture et l'écriture (ADR 0040). */
  conflit = false;
  /** Filtres reçus par la liste, dans l'ordre. */
  readonly filtres: FiltresCatalogue[] = [];

  constructor(denrees: readonly Denree[] = [], private readonly contenu: ContenuCatalogue = {}) {
    this.denrees = [...denrees];
  }

  lireReferences(): Promise<References> {
    if (this.contenu.panneReferences !== undefined) return Promise.reject(this.contenu.panneReferences);
    return Promise.resolve(this.contenu.references ?? AUCUNE_REFERENCE);
  }

  listerDenrees(filtres: FiltresCatalogue, page: number): Promise<PageListe<DenreeResume>> {
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    this.filtres.push(filtres);
    const retenues = this.denrees.filter((denree) => retenue(denree, filtres)).sort((a, b) => a.nom.localeCompare(b.nom));
    return Promise.resolve({ elements: retenues.slice((page - 1) * TAILLE, page * TAILLE).map(resume), page,
      totalPages: Math.max(1, Math.ceil(retenues.length / TAILLE)), total: retenues.length });
  }

  creerDenree(nouvelle: NouvelleDenree): Promise<string> {
    return executer(() => {
      exiger([...this.erreursFiche(nouvelle.code, nouvelle.nom, nouvelle.categorieId),
        ...(nouvelle.unitePrincipaleId === "" ? [{ champ: "unitePrincipaleId", code: "catalogue.denree.unite-inconnue" }] : [])]);
      this.verifierCode(nouvelle.code, "");
      const id = this.nouvelId();
      this.denrees.push({ id, code: nouvelle.code.trim().toUpperCase(), nom: nouvelle.nom.trim(), categorieId: nouvelle.categorieId,
        unitePrincipaleId: nouvelle.unitePrincipaleId, estActive: true, version: 0, allergenes: [], valeursNutritives: null,
        conversions: [], articles: [] });
      return id;
    });
  }

  lireDenree(id: string): Promise<Denree> {
    if (this.contenu.panne !== undefined) return Promise.reject(this.contenu.panne);
    return executer(() => this.trouver(id));
  }

  modifierDenree(id: string, modification: ModificationDenree, version: number): Promise<void> {
    return this.ecrire(id, version, (denree) => {
      exiger(this.erreursFiche(modification.code, modification.nom, modification.categorieId));
      this.verifierCode(modification.code, id);
      return { ...denree, code: modification.code.trim().toUpperCase(), nom: modification.nom.trim(), categorieId: modification.categorieId,
        allergenes: modification.allergenes };
    });
  }

  definirValeursNutritives(id: string, saisie: SaisieValeursNutritives, version: number): Promise<void> {
    return this.ecrire(id, version, (denree) => {
      exiger(saisie.base === "PORTION" && saisie.portionValeur.trim() === "" ? [{ champ: "portion", code: "catalogue.nutrition.portion-requise" }] : []);
      const nutriments = saisie.nutriments.filter((valeur) => valeur.quantite.trim() !== "")
        .map((valeur) => ({ nutriment: valeur.nutriment, quantite: Number(valeur.quantite), unite: "G", pourcentageValeurQuotidienne: null }));
      return { ...denree, valeursNutritives: { base: saisie.base === "PORTION" ? "PORTION" : "CENT_GRAMMES",
        portion: saisie.base === "PORTION" ? { valeur: Number(saisie.portionValeur), uniteId: saisie.portionUniteId } : null,
        source: saisie.source.trim() === "" ? null : saisie.source.trim(), reference: "SANTE_CANADA", nutriments } };
    });
  }

  definirConversions(id: string, conversions: readonly SaisieConversion[], version: number): Promise<void> {
    return this.ecrire(id, version, (denree) => {
      exiger(conversions.some((conversion) => conversion.uniteId === "" || !(Number(conversion.facteur) > 0))
        ? [{ champ: "conversions", code: "catalogue.conversion.facteur-invalide" }] : []);
      return { ...denree, conversions: conversions.map((conversion) => ({ uniteId: conversion.uniteId, facteur: Number(conversion.facteur) })) };
    });
  }

  ajouterArticle(id: string, article: NouvelArticle, version: number): Promise<string> {
    const articleId = this.nouvelId();
    return this.ecrire(id, version, (denree) => {
      exiger([...(article.fournisseurId === "" ? [{ champ: "fournisseurId", code: "catalogue.article.fournisseur-inconnu" }] : []),
        ...(article.codeProduit.trim() === "" ? [{ champ: "codeProduit", code: "catalogue.article.code-invalide" }] : [])]);
      return { ...denree, articles: [...denree.articles, { id: articleId, fournisseurId: article.fournisseurId, codeProduit: article.codeProduit.trim(),
        format: article.format.trim(), uniteCommandeId: article.uniteCommandeId, facteur: Number(article.facteur), estActif: true }] };
    }).then(() => articleId);
  }

  retirerArticle(id: string, articleId: string, version: number): Promise<void> {
    return this.ecrire(id, version, (denree) => ({ ...denree,
      articles: denree.articles.map((article) => (article.id === articleId ? { ...article, estActif: false } : article)) }));
  }

  retirerDenree(id: string, version: number): Promise<void> {
    return this.ecrire(id, version, (denree) => ({ ...denree, estActive: false }));
  }

  private ecrire(id: string, version: number, modification: (denree: Denree) => Denree): Promise<void> {
    return executer(() => {
      const denree = this.trouver(id);
      if (this.conflit || version !== denree.version) {
        throw new ErreurApi(409, "commun.conflit.modification-concurrente", [], { auteur: "Camille Roy", modifieLe: "2026-12-04T15:30:00Z" });
      }
      if (!denree.estActive) throw new ErreurApi(409, "catalogue.denree.retiree");
      const modifiee = modification(denree);
      this.denrees[this.denrees.indexOf(denree)] = { ...modifiee, version: denree.version + 1 };
    });
  }

  private erreursFiche(code: string, nom: string, categorieId: string): ErreurDeChamp[] {
    return [...(code.trim() === "" ? [{ champ: "code", code: "catalogue.denree.code-invalide" }] : []),
      ...(nom.trim().length < 2 ? [{ champ: "nom", code: "catalogue.denree.nom-invalide" }] : []),
      ...(categorieId === "" ? [{ champ: "categorieId", code: "catalogue.denree.categorie-inconnue" }] : [])];
  }

  private verifierCode(code: string, sauf: string): void {
    if (this.denrees.some((denree) => denree.id !== sauf && denree.code === code.trim().toUpperCase())) {
      throw new ErreurApi(409, "catalogue.denree.code-deja-utilise");
    }
  }

  private trouver(id: string): Denree {
    const denree = this.denrees.find((candidate) => candidate.id === id);
    if (denree === undefined) throw new ErreurApi(404, "catalogue.denree.introuvable");
    return denree;
  }

  private nouvelId(): string {
    this.compteur += 1;
    return `id-${String(this.compteur)}`;
  }
}

function retenue(denree: Denree, filtres: FiltresCatalogue): boolean {
  const motif = filtres.recherche.trim().toLowerCase();
  const trouvee = motif === "" || [denree.nom, denree.code, ...denree.articles.map((article) => article.codeProduit)]
    .some((texte) => texte.toLowerCase().includes(motif));
  return trouvee && (filtres.categorieId === "" || denree.categorieId === filtres.categorieId)
    && (filtres.allergeneId === "" || denree.allergenes.some((allergene) => allergene.allergeneId === filtres.allergeneId))
    && (filtres.inclureRetirees || denree.estActive);
}

function resume(denree: Denree): DenreeResume {
  return { id: denree.id, code: denree.code, nom: denree.nom, categorieId: denree.categorieId, unitePrincipaleId: denree.unitePrincipaleId,
    nombreFournisseurs: new Set(denree.articles.filter((article) => article.estActif).map((article) => article.fournisseurId)).size,
    allergenes: denree.allergenes, estActive: denree.estActive };
}

function exiger(erreurs: readonly ErreurDeChamp[]): void {
  if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
}

function executer<T>(action: () => T): Promise<T> {
  try {
    return Promise.resolve(action());
  } catch (erreur) {
    return Promise.reject(erreur instanceof Error ? erreur : new Error(String(erreur)));
  }
}
