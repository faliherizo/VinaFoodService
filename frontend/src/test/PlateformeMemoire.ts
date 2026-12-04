import type { PlateformeGateway } from "../locataire/application/port/PlateformeGateway";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";
import type { Abonnement, FournisseurIdentiteTenant, ContenuOffre, ContenuTaxe, Destruction, FormatPrefactures, Locataire, ModuleLocataire, ModulePlateforme,
  NouveauLocataire, NouvelleOffre, NouvelleTaxe, Offre, PageLocataires, Prefacture, TarifSaisi, Taxe } from "../locataire/domaine/modele/Locataire";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { CriteresReleves, PageReleves } from "../locataire/domaine/modele/Licences";
import { RelevesLicencesMemoire } from "./RelevesLicencesMemoire";

const refus = (champ: string, code: string) => new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]);
const regle = (code: string) => new ErreurApi(422, code, []);
const conflit = (code: string) => new ErreurApi(409, code, []);

/** Doublure de la console : registre en mémoire, mêmes refus que l'API (champ, statut, double validation). */
export class PlateformeMemoire implements PlateformeGateway {
  locataires: Locataire[] = [];
  destructions = new Map<string, Destruction>();
  /** Sujet de l'opérateur courant : l'approbateur doit différer du demandeur. */
  operateur = "operateur-a";
  /** Simule un opérateur sans la permission de lecture du registre. */
  estRefuse = false;
  /** Modules proposés à chaque tenant (MT-10 a) : socle, module requis et module qui en dépend. */
  catalogueModules: readonly ModuleLocataire[] = [
    { code: "identite", estSocle: true, estActif: true, dependances: [] },
    { code: "integration", estSocle: false, estActif: true, dependances: [] },
    { code: "laboratoire", estSocle: false, estActif: true, dependances: ["integration"] },
  ];
  inactifs = new Map<string, readonly string[]>();
  /** Simule un refus de lecture des modules. */
  estModulesRefuses = false;
  /** Catalogue des offres (MT-10 b), offre souscrite par tenant et utilisateurs actifs par tenant. */
  catalogueOffres: Offre[] = [];
  abonnements = new Map<string, string>();
  licencesActives = new Map<string, number>();
  /** Simule un refus de lecture du catalogue des offres, ou de l'abonnement d'un tenant. */
  estOffresRefusees = false;
  estAbonnementRefuse = false;
  /** Taxes et préfactures (MT-10 c) ; fichiers exportés demandés (période et format). */
  taxesPlateforme: Taxe[] = [];
  prefacturesPlateforme: Prefacture[] = [];
  exports: string[] = [];
  /** Historique des licences par tenant (VF-32) ; un tenant absent du registre rend 404, comme l'API. */
  relevesParTenant = new Map<string, RelevesLicencesMemoire>();

  lister(page: number): Promise<PageLocataires> {
    if (this.estRefuse) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    return Promise.resolve({ elements: this.locataires.slice((page - 1) * 20, page * 20), page,
      totalPages: Math.ceil(this.locataires.length / 20), total: this.locataires.length });
  }

  lire(id: string): Promise<Locataire> {
    const locataire = this.locataires.find((candidat) => candidat.id === id);
    return locataire === undefined ? Promise.reject(new ErreurApi(404, "locataire.introuvable", [])) : Promise.resolve(locataire);
  }

  inscrire(nouveau: NouveauLocataire): Promise<string> {
    if (!/^[a-z0-9][a-z0-9-]{1,39}$/.test(nouveau.code)) return Promise.reject(refus("code", "locataire.code-invalide"));
    if (!nouveau.languesActives.includes("fr-CA")) return Promise.reject(refus("languesActives", "locataire.langues-invalides"));
    const id = `t-${String(this.locataires.length + 1)}`;
    this.locataires.push({ ...nouveau, id, statut: "ACTIF", motifSuspension: null });
    return Promise.resolve(id);
  }

  suspendre(id: string, motif: string): Promise<void> {
    if (motif.trim().length < 10) return Promise.reject(refus("motif", "locataire.motif-invalide"));
    this.remplacer(id, { statut: "SUSPENDU", motifSuspension: motif.trim() });
    return Promise.resolve();
  }

  reactiver(id: string): Promise<void> {
    if (this.destructions.get(id)?.attestation != null) return Promise.reject(regle("locataire.detruit"));
    this.remplacer(id, { statut: "ACTIF", motifSuspension: null });
    return Promise.resolve();
  }

  destruction(id: string): Promise<Destruction | null> {
    if (this.estRefuse) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    return Promise.resolve(this.destructions.get(id) ?? null);
  }

  demanderDestruction(id: string, motif: string, codeConfirmation: string): Promise<void> {
    const locataire = this.locataires.find((candidat) => candidat.id === id);
    if (locataire?.code !== codeConfirmation) return Promise.reject(refus("codeConfirmation", "locataire.code-confirmation-incorrect"));
    this.destructions.set(id, { demandeur: this.operateur, motif, demandeeLe: "2026-11-12T20:00:00Z", attestation: null });
    return Promise.resolve();
  }

  approuverDestruction(id: string): Promise<void> {
    const demande = this.destructions.get(id);
    if (demande === undefined) return Promise.reject(regle("locataire.destruction-introuvable"));
    if (demande.demandeur === this.operateur) return Promise.reject(regle("locataire.destruction-meme-personne"));
    this.destructions.set(id, { ...demande, attestation: { approbateur: this.operateur, executeeLe: "2026-11-12T21:00:00Z",
      decompte: { "patient.patient": 3, "parcours.sejour": 1 }, total: 4, sauvegardesExpirentLe: "2026-12-17T21:00:00Z", empreinte: "a".repeat(64) } });
    return Promise.resolve();
  }

  private remplacer(id: string, changement: Partial<Locataire>): void {
    this.locataires = this.locataires.map((locataire) => (locataire.id === id ? { ...locataire, ...changement } : locataire));
  }

  modules(id: string): Promise<readonly ModuleLocataire[]> {
    if (this.estModulesRefuses) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    const inactifs = this.inactifs.get(id) ?? [];
    return Promise.resolve(this.catalogueModules.map((module) => ({ ...module, estActif: !inactifs.includes(module.code) })));
  }

  readonly fournisseurs = new Map<string, FournisseurIdentiteTenant>();

  estFournisseurRefuse = false;

  fournisseurIdentite(id: string): Promise<FournisseurIdentiteTenant | null> {
    if (this.estFournisseurRefuse) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    return Promise.resolve(this.fournisseurs.get(id) ?? null);
  }

  /** Même règle que l'API : émetteur en HTTPS. */
  definirFournisseurIdentite(id: string, fournisseur: FournisseurIdentiteTenant): Promise<void> {
    if (!fournisseur.emetteur.startsWith("https://")) return Promise.reject(refus("emetteur", "locataire.fournisseur.adresse-invalide"));
    this.fournisseurs.set(id, fournisseur);
    return Promise.resolve();
  }

  definirModules(id: string, inactifs: readonly string[]): Promise<void> {
    const requis = this.catalogueModules.filter((module) => !inactifs.includes(module.code))
      .some((actif) => actif.dependances.some((code) => inactifs.includes(code)));
    if (requis) return Promise.reject(refus("inactifs", "locataire.module-dependance"));
    this.inactifs.set(id, inactifs);
    return Promise.resolve();
  }

  /** Simule un refus de lecture du catalogue des modules de la plateforme. */
  estModulesPlateformeRefuses = false;

  modulesPlateforme(): Promise<readonly ModulePlateforme[]> {
    if (this.estModulesPlateformeRefuses) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    return Promise.resolve(this.catalogueModules.map(({ code, estSocle, dependances }) => ({ code, estSocle, dependances })));
  }

  offres(): Promise<readonly Offre[]> {
    if (this.estOffresRefusees) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    return Promise.resolve([...this.catalogueOffres]);
  }

  creerOffre(nouvelle: NouvelleOffre): Promise<string> {
    if (!/^[a-z0-9][a-z0-9-]{1,39}$/.test(nouvelle.code)) return Promise.reject(refus("code", "locataire.offre.code-invalide"));
    const id = `o-${String(this.catalogueOffres.length + 1)}`;
    return this.valider(nouvelle).then(() => {
      this.catalogueOffres.push({ ...nouvelle, id, licencesIncluses: Number(nouvelle.licencesIncluses), tarif: { abonnement: 0, licenceEnSus: 0, modules: {} } });
      return id;
    });
  }

  modifierOffre(id: string, contenu: ContenuOffre): Promise<void> {
    const recomposee = this.catalogueOffres.some((offre) => offre.id === id && composition(offre) !== composition(contenu));
    if (recomposee && [...this.abonnements.values()].includes(id)) return Promise.reject(conflit("locataire.offre.en-usage"));
    return this.valider(contenu).then(() => {
      this.catalogueOffres = this.catalogueOffres.map((offre) => (offre.id === id
        ? { ...offre, ...contenu, licencesIncluses: Number(contenu.licencesIncluses) } : offre));
    });
  }

  abonnement(id: string): Promise<Abonnement> {
    if (this.estAbonnementRefuse) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    const offre = this.catalogueOffres.find((candidate) => candidate.id === this.abonnements.get(id)) ?? null;
    return Promise.resolve({ offre, licencesActives: this.actives(id) });
  }

  attribuerOffre(id: string, offre: string | null): Promise<void> {
    const choisie = this.catalogueOffres.find((candidate) => candidate.id === offre);
    if (choisie === undefined) return Promise.reject(refus("offre", "locataire.offre.obligatoire"));
    if (this.actives(id) > (choisie.plafondLicences ?? Number.POSITIVE_INFINITY)) return Promise.reject(conflit("locataire.offre.plafond-depasse"));
    this.abonnements.set(id, choisie.id);
    this.inactifs.set(id, this.catalogueModules.filter((module) => !module.estSocle && !choisie.modulesInclus.includes(module.code))
      .map((module) => module.code));
    return Promise.resolve();
  }

  private actives(id: string): number {
    return this.licencesActives.get(id) ?? 0;
  }

  /** Même refus que l'API pour un module requis absent de l'offre (les autres refus de saisie sont vérifiés côté serveur). */
  private valider(contenu: ContenuOffre): Promise<void> {
    const permis = [...contenu.modulesInclus, ...contenu.modulesOptionnels];
    const manquant = this.catalogueModules.filter((module) => permis.includes(module.code))
      .some((module) => module.dependances.some((code) => !permis.includes(code)));
    return manquant ? Promise.reject(refus("modulesInclus", "locataire.offre.dependance-hors-offre")) : Promise.resolve();
  }

  definirTarif(offre: string, tarif: TarifSaisi): Promise<void> {
    if (tarif.abonnement === null || tarif.abonnement < 0) return Promise.reject(refus("abonnement", "locataire.tarif.montant-invalide"));
    const modules = Object.fromEntries(Object.entries(tarif.modules).map(([code, prix]) => [code, Number(prix)]));
    this.catalogueOffres = this.catalogueOffres.map((candidate) => (candidate.id === offre
      ? { ...candidate, tarif: { abonnement: tarif.abonnement ?? 0, licenceEnSus: Number(tarif.licenceEnSus), modules } } : candidate));
    return Promise.resolve();
  }

  taxes(): Promise<readonly Taxe[]> {
    return Promise.resolve([...this.taxesPlateforme]);
  }

  creerTaxe(nouvelle: NouvelleTaxe): Promise<string> {
    if (nouvelle.taux === null || nouvelle.taux > 100) return Promise.reject(refus("taux", "locataire.taxe.taux-invalide"));
    const id = `x-${String(this.taxesPlateforme.length + 1)}`;
    this.taxesPlateforme.push({ ...nouvelle, id, taux: nouvelle.taux, ordre: Number(nouvelle.ordre) });
    return Promise.resolve(id);
  }

  modifierTaxe(id: string, contenu: ContenuTaxe): Promise<void> {
    this.taxesPlateforme = this.taxesPlateforme.map((taxe) => (taxe.id === id
      ? { ...taxe, ...contenu, taux: Number(contenu.taux), ordre: Number(contenu.ordre) } : taxe));
    return Promise.resolve();
  }

  prefactures(periode: string): Promise<readonly Prefacture[]> {
    return Promise.resolve(this.prefacturesPlateforme.filter((prefacture) => prefacture.periode === periode));
  }

  /** Une préfacture d'un abonnement de 1 000 $ par tenant abonné ; une préfacture validée n'est pas recalculée. */
  calculerPrefactures(periode: string): Promise<number> {
    if (!/^\d{4}-\d{2}$/.test(periode)) return Promise.reject(refus("periode", "locataire.prefacture.periode-invalide"));
    const aCalculer = [...this.abonnements.keys()].filter((tenant) => !this.prefacturesPlateforme.some((prefacture) =>
      prefacture.locataire === tenant && prefacture.periode === periode));
    this.prefacturesPlateforme.push(...aCalculer.map((tenant) => prefactureDe(tenant, periode)));
    return Promise.resolve(aCalculer.length);
  }

  validerPrefacture(id: string): Promise<void> {
    if (this.prefacturesPlateforme.some((prefacture) => prefacture.id === id && prefacture.valideePar !== null)) {
      return Promise.reject(conflit("locataire.prefacture.deja-validee"));
    }
    this.prefacturesPlateforme = this.prefacturesPlateforme.map((prefacture) => (prefacture.id === id
      ? { ...prefacture, valideePar: this.operateur, valideeLe: "2026-12-01T15:00:00Z" } : prefacture));
    return Promise.resolve();
  }

  exporterPrefactures(periode: string, format: FormatPrefactures): Promise<FichierTelecharge> {
    this.exports.push(`${periode}.${format}`);
    return Promise.resolve({ nom: `prefactures-${periode}.${format}`, contenu: new Blob(["export"]) });
  }

  relevesLicences(id: string, criteres: CriteresReleves, page: number): Promise<PageReleves> {
    if (!this.locataires.some((locataire) => locataire.id === id)) return Promise.reject(new ErreurApi(404, "locataire.introuvable", []));
    return (this.relevesParTenant.get(id) ?? new RelevesLicencesMemoire()).releves(criteres, page);
  }
}

/** Préfacture d'essai : abonnement de 1 000 $ et TPS de 5 %. */
function prefactureDe(tenant: string, periode: string): Prefacture {
  return { id: `p-${tenant}-${periode}`, periode, locataire: tenant, codeLocataire: tenant, nomLocataire: `Tenant ${tenant}`,
    lignes: [{ type: "ABONNEMENT", reference: "essentielle", quantite: 1, prixUnitaire: 1000, montant: 1000 }],
    taxes: [{ code: "TPS", libelle: "TPS", taux: 5, montant: 50 }], sousTotal: 1000, total: 1050, valideePar: null, valideeLe: null };
}

/** Composition comparable d'une offre : modules inclus puis optionnels. */
function composition(contenu: ContenuOffre): string {
  return `${contenu.modulesInclus.join()}|${contenu.modulesOptionnels.join()}`;
}
