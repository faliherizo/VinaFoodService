import type { ConfigurationGateway } from "../configuration/application/port/ConfigurationGateway";
import type { CatalogueTenant, ChampSaisi, Formulaire, NouveauFormulaire } from "../configuration/domaine/modele/Formulaire";
import type { BlocAide, ComplementAide } from "../configuration/domaine/modele/Aide";
import { estLienSur } from "../configuration/domaine/regle/aide";
import type { ContenuProfil, ProfilComposition, RoleTableau, Session, TableauDeBord } from "../configuration/domaine/modele/Session";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";

const INDICATEURS = ["COMMANDES_A_VALIDER", "COMMANDES_ENVOYEES"];

/** Toutes les permissions de lecture et d'administration : la navigation complète des tests existants. */
export const TOUTES_PERMISSIONS = ["patient.lire", "approvisionnement.lire", "laboratoire.lire", "referentiel.lire", "identite.lire",
  "organisation.lire", "audit.configuration.lire", "configuration.administrer", "notification.administrer", "retention.administrer",
  "portabilite.exporter", "audit.consultations.lire", "securite.evenements.gerer",
  "prevision.lire", "menu.lire", "catalogue.lire"];

/** Doublure de la session et du tableau de bord ; par défaut, un utilisateur qui voit tout, tableau par défaut. */
export class ConfigurationMemoire implements ConfigurationGateway {
  permissions: readonly string[] = TOUTES_PERMISSIONS;
  formulaires: Formulaire[] = [];
  catalogues: readonly CatalogueTenant[] = [{ id: "k-sites", code: "sites" }];
  /** Simule la publication tentée par l'auteur du brouillon (séparation des tâches). */
  publicationRefusee = false;
  private compteur = 0;
  retenus: readonly string[] | null = null;
  /** Profils de composition (VF-52) et rôles du tenant ; un rôle déjà pris ou une version dépassée sont refusés. */
  profils: ProfilComposition[] = [];
  roles: readonly RoleTableau[] = [{ id: "r-chef", nom: "Chef de cuisine" }, { id: "r-direction", nom: "Direction" }];
  complements: ComplementAide[] = [];

  lireSession(): Promise<Session> {
    return Promise.resolve({ sujet: "moi", permissions: this.permissions, indicateurs: this.retenus ?? INDICATEURS });
  }

  lireTableauDeBord(): Promise<TableauDeBord> {
    return Promise.resolve({ indicateurs: this.retenus ?? INDICATEURS, disponibles: INDICATEURS, estParDefaut: this.retenus === null,
      profils: [...this.profils], roles: this.roles });
  }

  creerProfil(contenu: ContenuProfil): Promise<string> {
    const refuse = this.refusProfil(contenu, null);
    if (refuse !== null) return refuse;
    this.compteur += 1;
    const id = `p-${String(this.compteur)}`;
    this.profils = [...this.profils, { id, ...contenu, priorite: contenu.priorite ?? 0, version: 0 }];
    return Promise.resolve(id);
  }

  modifierProfil(profil: string, contenu: ContenuProfil, version: number): Promise<void> {
    const actuel = this.profils.find((p) => p.id === profil);
    if (actuel?.version !== version) return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente"));
    const refuse = this.refusProfil(contenu, profil);
    if (refuse !== null) return refuse;
    this.profils = this.profils.map((p) => (p.id === profil ? { id: p.id, ...contenu, priorite: contenu.priorite ?? 0, version: version + 1 } : p));
    return Promise.resolve();
  }

  retirerProfil(profil: string): Promise<void> {
    this.profils = this.profils.filter((p) => p.id !== profil);
    return Promise.resolve();
  }

  private refusProfil(contenu: ContenuProfil, soi: string | null): Promise<never> | null {
    if (contenu.nom.trim() === "") return refus("nom", "configuration.tableau.profil-nom-invalide");
    if (contenu.priorite === null) return refus("priorite", "configuration.tableau.profil-priorite-invalide");
    const pris = contenu.roles.findIndex((role) => this.profils.some((p) => p.id !== soi && p.roles.includes(role)));
    if (pris >= 0) return refus(`roles[${String(pris)}]`, "configuration.tableau.role-deja-rattache");
    if (contenu.indicateurs.length === 0) return refus("indicateurs", "configuration.tableau.nombre-invalide");
    return null;
  }

  definirTableauDeBord(indicateurs: readonly string[]): Promise<void> {
    if (indicateurs.length === 0) {
      return refus("indicateurs", "configuration.tableau.nombre-invalide");
    }
    this.retenus = [...indicateurs];
    return Promise.resolve();
  }

  listerFormulaires(): Promise<readonly Formulaire[]> {
    return Promise.resolve([...this.formulaires]);
  }

  creerFormulaire(nouveau: NouveauFormulaire): Promise<string> {
    if (nouveau.code === "") return refus("code", "configuration.formulaire.code-invalide");
    const vide = nouveau.champs.findIndex((champ) => champ.code === "");
    if (vide >= 0) return refus(`champs[${String(vide)}].code`, "configuration.formulaire.champ-code-invalide");
    this.compteur += 1;
    const id = `f-${String(this.compteur)}`;
    this.formulaires = [...this.formulaires, { id, code: nouveau.code, libelles: { "fr-CA": nouveau.libelleFr },
      versions: [{ numero: 1, champs: nouveau.champs.map(champ), redigePar: "moi", publiePar: null }] }];
    return Promise.resolve(id);
  }

  redigerFormulaire(formulaire: string, champs: readonly ChampSaisi[]): Promise<void> {
    this.formulaires = this.formulaires.map((f) => {
      if (f.id !== formulaire) return f;
      const derniere = f.versions.at(-1);
      const numero = (derniere?.numero ?? 0) + ((derniere?.publiePar ?? null) === null ? 0 : 1);
      const autres = f.versions.filter((v) => v.numero !== numero);
      return { ...f, versions: [...autres, { numero, champs: champs.map(champ), redigePar: "moi", publiePar: null }] };
    });
    return Promise.resolve();
  }

  publierFormulaire(formulaire: string): Promise<void> {
    if (this.publicationRefusee) return Promise.reject(new ErreurApi(422, "configuration.formulaire.publication-par-auteur"));
    this.formulaires = this.formulaires.map((f) => (f.id === formulaire
      ? { ...f, versions: f.versions.map((v, rang) => (rang === f.versions.length - 1 ? { ...v, publiePar: "autre" } : v)) } : f));
    return Promise.resolve();
  }

  listerCatalogues(): Promise<readonly CatalogueTenant[]> {
    return Promise.resolve(this.catalogues);
  }

  lireComplementAide(cle: string): Promise<ComplementAide | null> {
    return Promise.resolve(this.complements.find((complement) => complement.cle === cle) ?? null);
  }

  listerComplementsAide(): Promise<readonly ComplementAide[]> {
    return Promise.resolve([...this.complements].sort((a, b) => a.cle.localeCompare(b.cle)));
  }

  /** Mêmes refus que l'API : fr-CA requis, lien sûr (premier bloc fautif désigné). */
  definirComplementAide(cle: string, blocs: Readonly<Record<string, readonly BlocAide[]>>): Promise<void> {
    if ((blocs["fr-CA"] ?? []).length === 0) return refus("blocs.fr-CA", "configuration.aide.francais-requis");
    for (const [langue, liste] of Object.entries(blocs)) {
      const fautif = liste.findIndex((bloc) => bloc.type === "LIEN" && !estLienSur(bloc.adresse));
      if (fautif >= 0) return refus(`blocs.${langue}[${String(fautif)}].adresse`, "configuration.aide.lien-invalide");
    }
    this.complements = [...this.complements.filter((complement) => complement.cle !== cle), { cle, blocs }];
    return Promise.resolve();
  }

  retirerComplementAide(cle: string): Promise<void> {
    this.complements = this.complements.filter((complement) => complement.cle !== cle);
    return Promise.resolve();
  }
}

function refus(champ: string, code: string): Promise<never> {
  return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]));
}

function champ(saisi: ChampSaisi): Formulaire["versions"][number]["champs"][number] {
  return { code: saisi.code, libelles: { "fr-CA": saisi.libelle }, type: saisi.type, estObligatoire: saisi.estObligatoire,
    catalogueId: saisi.catalogueId === "" ? null : saisi.catalogueId };
}
