import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { OrganisationGateway } from "../organisation/application/port/OrganisationGateway";
import type {
  DesignationCatalogues, Installation, LieuStockage, ModificationInstallation, NouveauLieuStockage, NouvelleInstallation, NouvelleStructure,
  ParametresOrganisation, Region, TypeStructure,
} from "../organisation/domaine/modele/Installation";

const CODE = /^[A-Z0-9][A-Z0-9_-]{0,29}$/;
const INVALIDE = "commun.validation.invalide";

/** Contenu initial de la doublure ; `panne` fait échouer la lecture des sites. */
export interface ContenuOrganisation {
  readonly panne?: Error;
  readonly types?: readonly TypeStructure[];
  readonly typesLieux?: readonly TypeStructure[];
  readonly regions?: readonly Region[];
}

/** Doublure en mémoire : mêmes refus que l'API (validation 400 par champ, code en double 409, site fermé 422, 404). */
export class OrganisationMemoire implements OrganisationGateway {
  private readonly installations: Installation[];
  private readonly lieux: LieuStockage[] = [];
  private readonly regions: Region[];
  private readonly contenu: ContenuOrganisation;
  private readonly auteurs = new Map<string, { readonly auteur: string; readonly modifieLe: string }>();
  private panneRelecture: Error | undefined;
  private compteur = 0;

  constructor(installations: readonly Installation[] = [], contenu: ContenuOrganisation = {}) {
    this.installations = [...installations];
    this.regions = [...(contenu.regions ?? [])];
    this.contenu = contenu;
  }

  /** Paramètres renvoyés et désignations reçues ; un catalogue absent de la liste est refusé comme par l'API. */
  parametres: ParametresOrganisation = { catalogueTypesInstallationId: null, catalogueTypesLieuxId: null, catalogues: [] };

  listerTypes(): Promise<readonly TypeStructure[]> {
    return Promise.resolve([...(this.contenu.types ?? [])]);
  }

  listerTypesLieux(): Promise<readonly TypeStructure[]> {
    return Promise.resolve([...(this.contenu.typesLieux ?? [])]);
  }

  lireParametres(): Promise<ParametresOrganisation> {
    return Promise.resolve(this.parametres);
  }

  designerCatalogues(designation: DesignationCatalogues): Promise<void> {
    return this.executer(() => {
      const erreurs = [
        ...this.catalogueInconnu(designation.typesSite, "catalogueTypesInstallationId"),
        ...this.catalogueInconnu(designation.typesLieux, "catalogueTypesLieuxId"),
      ];
      if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
      this.parametres = { ...this.parametres, catalogueTypesInstallationId: designation.typesSite || null,
        catalogueTypesLieuxId: designation.typesLieux || null };
    });
  }

  listerInstallations(): Promise<readonly Installation[]> {
    return this.contenu.panne === undefined ? Promise.resolve([...this.installations]) : Promise.reject(this.contenu.panne);
  }

  creerInstallation(nouvelle: NouvelleInstallation): Promise<string> {
    return this.executer(() => {
      OrganisationMemoire.valider(nouvelle, this.erreursImplantation(nouvelle));
      if (this.installations.some((installation) => installation.code === nouvelle.code)) {
        throw new ErreurApi(409, "organisation.installation.code-deja-utilise");
      }
      const id = this.nouvelId();
      this.installations.push({ id, code: nouvelle.code, nom: nouvelle.nom, activeDu: nouvelle.activeDu || "2026-11-10", activeAu: null,
        estActive: true, typeId: nouvelle.typeId || null, regionId: nouvelle.regionId || null, fuseau: nouvelle.fuseau || "America/Toronto",
        capacite: nouvelle.capacite === "" ? null : Number(nouvelle.capacite), version: 0 });
      return id;
    });
  }

  lireInstallation(installation: string): Promise<Installation> {
    return this.panneRelecture === undefined ? this.executer(() => this.trouver(installation)) : Promise.reject(this.panneRelecture);
  }

  /** La relecture du site échoue désormais (ex. session expirée entre-temps). */
  echouerRelecture(erreur: Error): void {
    this.panneRelecture = erreur;
  }

  modifierInstallation(installation: string, modification: ModificationInstallation, version: number): Promise<void> {
    return this.executer(() => {
      const trouvee = this.trouver(installation);
      const erreurs = [
        ...(modification.nom.trim().length >= 2 ? [] : [{ champ: "nom", code: "organisation.nom-invalide" }]),
        ...(modification.fuseau === "" ? [{ champ: "fuseau", code: "organisation.fuseau-invalide" }] : []),
        ...this.erreursImplantation({ code: trouvee.code, activeDu: "", typeId: "", ...modification }),
      ];
      if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
      if (trouvee.activeAu !== null) throw new ErreurApi(422, "organisation.installation.fermee");
      if (trouvee.version !== version) {
        throw new ErreurApi(409, "commun.conflit.modification-concurrente", [],
          this.auteurs.get(installation) ?? { auteur: "Une autre personne", modifieLe: "2026-11-10T14:00:00Z" });
      }
      this.remplacer({ ...trouvee, nom: modification.nom, fuseau: modification.fuseau, regionId: modification.regionId || null,
        capacite: modification.capacite === "" ? null : Number(modification.capacite), version: version + 1 });
    });
  }

  /** L'autre session enregistre une nouvelle version du site (ADR 0040). */
  modifierParAutrui(installation: string, nom: string, auteur: string, modifieLe: string): void {
    const trouvee = this.trouver(installation);
    this.remplacer({ ...trouvee, nom, version: trouvee.version + 1 });
    this.auteurs.set(installation, { auteur, modifieLe });
  }

  fermerInstallation(installation: string, date: string): Promise<void> {
    return this.executer(() => {
      if (date === "") throw new ErreurApi(400, INVALIDE, [{ champ: "date", code: "organisation.installation.date-requise" }]);
      const trouvee = this.trouver(installation);
      this.remplacer({ ...trouvee, activeAu: date, estActive: false, version: trouvee.version + 1 });
    });
  }

  listerLieuxStockage(installation: string): Promise<readonly LieuStockage[]> {
    return this.executer(() => {
      this.trouver(installation);
      return this.lieux.filter((lieu) => lieu.installationId === installation);
    });
  }

  ouvrirLieuStockage(installation: string, nouveau: NouveauLieuStockage): Promise<string> {
    return this.executer(() => {
      OrganisationMemoire.valider(nouveau, OrganisationMemoire.typeInconnu(nouveau.typeId, this.contenu.typesLieux,
        "organisation.lieu-stockage.type-inconnu"));
      if (this.trouver(installation).activeAu !== null) throw new ErreurApi(422, "organisation.installation.fermee");
      if (this.lieux.some((lieu) => lieu.installationId === installation && lieu.code === nouveau.code)) {
        throw new ErreurApi(409, "organisation.lieu-stockage.code-deja-utilise");
      }
      const id = this.nouvelId();
      this.lieux.push({ id, installationId: installation, code: nouveau.code, nom: nouveau.nom, typeId: nouveau.typeId || null });
      return id;
    });
  }

  listerRegions(): Promise<readonly Region[]> {
    return Promise.resolve([...this.regions].sort((a, b) => a.code.localeCompare(b.code)));
  }

  creerRegion(nouvelle: NouvelleStructure): Promise<string> {
    return this.executer(() => {
      OrganisationMemoire.valider(nouvelle, []);
      if (this.regions.some((region) => region.code === nouvelle.code)) throw new ErreurApi(409, "organisation.region.code-deja-utilise");
      const id = this.nouvelId();
      this.regions.push({ id, code: nouvelle.code, nom: nouvelle.nom });
      return id;
    });
  }

  private erreursImplantation(nouvelle: NouvelleInstallation) {
    const capacite = Number(nouvelle.capacite);
    return [
      ...(nouvelle.capacite === "" || (Number.isInteger(capacite) && capacite >= 1 && capacite <= 100_000)
        ? [] : [{ champ: "capacite", code: "organisation.capacite-invalide" }]),
      ...(nouvelle.regionId === "" || this.regions.some((region) => region.id === nouvelle.regionId)
        ? [] : [{ champ: "regionId", code: "organisation.installation.region-inconnue" }]),
      ...OrganisationMemoire.typeInconnu(nouvelle.typeId, this.contenu.types, "organisation.installation.type-inconnu"),
    ];
  }

  private catalogueInconnu(catalogue: string, champ: string) {
    return catalogue === "" || this.parametres.catalogues.some((candidat) => candidat.id === catalogue)
      ? [] : [{ champ, code: "organisation.parametres.catalogue-inconnu" }];
  }

  private static typeInconnu(typeId: string, types: readonly TypeStructure[] = [], code: string) {
    return typeId === "" || types.some((type) => type.id === typeId && type.estEnVigueur) ? [] : [{ champ: "typeId", code }];
  }

  private trouver(id: string): Installation {
    const installation = this.installations.find((candidate) => candidate.id === id);
    if (installation === undefined) throw new ErreurApi(404, "organisation.installation.introuvable");
    return installation;
  }

  private remplacer(installation: Installation): void {
    this.installations[this.installations.findIndex((candidate) => candidate.id === installation.id)] = installation;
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

  private static valider(nouvelle: NouvelleStructure, autres: readonly { champ: string; code: string }[]): void {
    const erreurs = [
      ...(CODE.test(nouvelle.code) ? [] : [{ champ: "code", code: "organisation.code-invalide" }]),
      ...(nouvelle.nom.trim().length >= 2 ? [] : [{ champ: "nom", code: "organisation.nom-invalide" }]),
      ...autres,
    ];
    if (erreurs.length > 0) throw new ErreurApi(400, INVALIDE, erreurs);
  }
}
