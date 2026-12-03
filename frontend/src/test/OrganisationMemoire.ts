import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { OrganisationGateway } from "../organisation/application/port/OrganisationGateway";
import type {
  Installation, NouvelleInstallation, NouvelleStructure, ParametresOrganisation, TypeInstallation, Unite,
} from "../organisation/domaine/modele/Installation";

const CODE = /^[A-Z0-9][A-Z0-9_-]{0,29}$/;

/** Doublure en mémoire : mêmes refus que l'API (validation 400, code en double 409, installation fermée 422, 404). */
export class OrganisationMemoire implements OrganisationGateway {
  private readonly installations: Installation[];
  private readonly unites: Unite[] = [];
  private compteur = 0;

  constructor(installations: readonly Installation[] = [], private readonly panne?: Error,
    private readonly types: readonly TypeInstallation[] = []) {
    this.installations = [...installations];
  }

  /** Paramètres renvoyés et désignations reçues ; un catalogue absent de la liste est refusé comme par l'API. */
  parametres: ParametresOrganisation = { catalogueTypesInstallationId: null, catalogues: [] };

  listerTypes(): Promise<readonly TypeInstallation[]> {
    return Promise.resolve([...this.types]);
  }

  lireParametres(): Promise<ParametresOrganisation> {
    return Promise.resolve(this.parametres);
  }

  designerCatalogueTypes(catalogue: string): Promise<void> {
    return this.executer(() => {
      if (catalogue !== "" && !this.parametres.catalogues.some((candidat) => candidat.id === catalogue)) {
        throw new ErreurApi(400, "commun.validation.invalide",
          [{ champ: "catalogueTypesInstallationId", code: "organisation.parametres.catalogue-inconnu" }]);
      }
      this.parametres = { ...this.parametres, catalogueTypesInstallationId: catalogue === "" ? null : catalogue };
    });
  }

  listerInstallations(): Promise<readonly Installation[]> {
    return this.panne === undefined ? Promise.resolve([...this.installations]) : Promise.reject(this.panne);
  }

  creerInstallation(nouvelle: NouvelleInstallation): Promise<string> {
    return this.executer(() => {
      OrganisationMemoire.valider(nouvelle);
      if (nouvelle.typeId !== "" && !this.types.some((type) => type.id === nouvelle.typeId && type.estEnVigueur)) {
        throw new ErreurApi(400, "commun.validation.invalide", [{ champ: "typeId", code: "organisation.installation.type-inconnu" }]);
      }
      if (this.installations.some((installation) => installation.code === nouvelle.code)) {
        throw new ErreurApi(409, "organisation.installation.code-deja-utilise");
      }
      const id = this.nouvelId();
      this.installations.push({ id, code: nouvelle.code, nom: nouvelle.nom, activeDu: nouvelle.activeDu || "2026-11-10", activeAu: null, estActive: true,
        typeId: nouvelle.typeId === "" ? null : nouvelle.typeId });
      return id;
    });
  }

  fermerInstallation(installation: string, date: string): Promise<void> {
    return this.executer(() => {
      if (date === "") throw new ErreurApi(400, "commun.validation.invalide", [{ champ: "date", code: "organisation.installation.date-requise" }]);
      const rang = this.installations.indexOf(this.trouver(installation));
      this.installations[rang] = { ...this.trouver(installation), activeAu: date, estActive: false };
    });
  }

  listerUnites(installation: string): Promise<readonly Unite[]> {
    return this.executer(() => {
      this.trouver(installation);
      return this.unites.filter((unite) => unite.installationId === installation);
    });
  }

  creerUnite(installation: string, nouvelle: NouvelleStructure): Promise<string> {
    return this.executer(() => {
      OrganisationMemoire.valider(nouvelle);
      if (this.trouver(installation).activeAu !== null) throw new ErreurApi(422, "organisation.installation.fermee");
      if (this.unites.some((unite) => unite.installationId === installation && unite.code === nouvelle.code)) {
        throw new ErreurApi(409, "organisation.unite.code-deja-utilise");
      }
      const id = this.nouvelId();
      this.unites.push({ id, installationId: installation, code: nouvelle.code, nom: nouvelle.nom });
      return id;
    });
  }

  private trouver(id: string): Installation {
    const installation = this.installations.find((candidate) => candidate.id === id);
    if (installation === undefined) throw new ErreurApi(404, "organisation.installation.introuvable");
    return installation;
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

  private static valider(nouvelle: NouvelleStructure): void {
    const erreurs = [
      ...(CODE.test(nouvelle.code) ? [] : [{ champ: "code", code: "organisation.code-invalide" }]),
      ...(nouvelle.nom.trim().length >= 2 ? [] : [{ champ: "nom", code: "organisation.nom-invalide" }]),
    ];
    if (erreurs.length > 0) throw new ErreurApi(400, "commun.validation.invalide", erreurs);
  }
}
