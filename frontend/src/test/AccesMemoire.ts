import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { AccesGateway } from "../identite/application/port/AccesGateway";
import type {
  Attribution, CibleRattachement, IdentiteExterne, InstallationPortee, Invitation, NouveauRole, NouvelleAttribution, NouvelUtilisateur, OrganisationRattachable, PageUtilisateurs,
  ParametresSession, PeriodeRattachement, RattachementUtilisateur, Role, SaisieParametresSession, Utilisateur,
} from "../identite/domaine/modele/Acces";

const PERMISSIONS = ["organisation.lire", "recette.lire", "referentiel.lire"];

/** Doublure en mémoire : mêmes refus que l'API (400 par champ, 409, 404). */
export class AccesMemoire implements AccesGateway {
  readonly roles: Role[];
  readonly utilisateurs: Utilisateur[];
  readonly attributions = new Map<string, Attribution[]>();
  readonly identites = new Map<string, IdentiteExterne[]>();
  invitations = 0;
  /** Lecture, détachement et invitation refusés (403), comme sans identite.administrer. */
  estIdentitesRefusees = false;
  private compteur = 0;

  constructor(roles: readonly Role[] = [], utilisateurs: readonly Utilisateur[] = [],
    private readonly installations: readonly InstallationPortee[] = []) {
    this.roles = [...roles];
    this.utilisateurs = [...utilisateurs];
  }

  listerPermissions(): Promise<readonly string[]> {
    return Promise.resolve(PERMISSIONS);
  }

  listerRoles(): Promise<readonly Role[]> {
    return Promise.resolve([...this.roles]);
  }

  creerRole(nouveau: NouveauRole): Promise<string> {
    return this.executer(() => {
      const erreurs = [
        ...(/^[a-z0-9][a-z0-9-]{1,39}$/.test(nouveau.code) ? [] : [{ champ: "code", code: "identite.role.code-invalide" }]),
        ...(nouveau.permissions.length > 0 ? [] : [{ champ: "permissions", code: "identite.role.permissions-invalides" }]),
      ];
      if (erreurs.length > 0) throw new ErreurApi(400, "commun.validation.invalide", erreurs);
      if (this.roles.some((role) => role.code === nouveau.code)) throw new ErreurApi(409, "identite.role.code-deja-utilise");
      const id = this.nouvelId();
      this.roles.push({ id, code: nouveau.code, nom: nouveau.nom, permissions: [...nouveau.permissions].sort() });
      return id;
    });
  }

  listerUtilisateurs(page: number): Promise<PageUtilisateurs> {
    return Promise.resolve({ elements: this.utilisateurs.slice((page - 1) * 2, page * 2), page,
      totalPages: Math.ceil(this.utilisateurs.length / 2) });
  }

  inscrireUtilisateur(nouvel: NouvelUtilisateur): Promise<string> {
    return this.executer(() => {
      if (nouvel.sujet === "") {
        throw new ErreurApi(400, "commun.validation.invalide", [{ champ: "sujet", code: "identite.utilisateur.sujet-invalide" }]);
      }
      const id = this.nouvelId();
      this.utilisateurs.push({ id, sujet: nouvel.sujet, nomAffiche: nouvel.nomAffiche, estActif: true });
      return id;
    });
  }

  changerEtat(id: string, actif: boolean): Promise<void> {
    return this.executer(() => {
      const rang = this.utilisateurs.findIndex((utilisateur) => utilisateur.id === id);
      const trouve = this.utilisateurs[rang];
      if (trouve === undefined) throw new ErreurApi(404, "identite.utilisateur.introuvable");
      this.utilisateurs[rang] = { ...trouve, estActif: actif };
    });
  }

  listerAttributions(utilisateur: string): Promise<readonly Attribution[]> {
    return Promise.resolve([...(this.attributions.get(utilisateur) ?? [])]);
  }

  attribuer(utilisateur: string, nouvelle: NouvelleAttribution): Promise<string> {
    return this.executer(() => {
      const role = this.roles.find((candidat) => candidat.id === nouvelle.roleId);
      if (role === undefined) {
        throw new ErreurApi(400, "commun.validation.invalide", [{ champ: "roleId", code: "identite.attribution.role-requis" }]);
      }
      const id = this.nouvelId();
      this.attributions.set(utilisateur, [...(this.attributions.get(utilisateur) ?? []),
        { id, roleId: role.id, codeRole: role.code, installationId: nouvelle.installationId === "" ? null : nouvelle.installationId }]);
      return id;
    });
  }

  retirerAttribution(utilisateur: string, attribution: string): Promise<void> {
    this.attributions.set(utilisateur, (this.attributions.get(utilisateur) ?? []).filter((existante) => existante.id !== attribution));
    return Promise.resolve();
  }

  listerIdentites(utilisateur: string): Promise<readonly IdentiteExterne[]> {
    if (this.estIdentitesRefusees) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    return Promise.resolve([...(this.identites.get(utilisateur) ?? [])]);
  }

  /** Même règle que l'API : identifiant sans espace, une seule fois par tenant. */
  rattacherIdentite(utilisateur: string, sujetExterne: string): Promise<string> {
    return this.executer(() => {
      const deja = [...this.identites.values()].flat().some((identite) => identite.sujetExterne === sujetExterne);
      if (!/^[!-~]{1,200}$/.test(sujetExterne)) {
        throw new ErreurApi(400, "commun.validation.invalide", [{ champ: "sujetExterne", code: "identite.externe.sujet-invalide" }]);
      }
      if (deja) throw new ErreurApi(409, "identite.externe.deja-rattachee", []);
      const id = this.nouvelId();
      this.identites.set(utilisateur, [...(this.identites.get(utilisateur) ?? []), { id, emetteur: "https://idp.exemple.ca/a", sujetExterne }]);
      return id;
    });
  }

  detacherIdentite(utilisateur: string, identite: string): Promise<void> {
    if (this.estIdentitesRefusees) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    this.identites.set(utilisateur, (this.identites.get(utilisateur) ?? []).filter((existante) => existante.id !== identite));
    return Promise.resolve();
  }

  inviter(): Promise<Invitation> {
    if (this.estIdentitesRefusees) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    this.invitations += 1;
    return Promise.resolve({ code: `code-${String(this.invitations)}`, expireLe: "2026-11-28T17:00:00Z" });
  }

  inactiviteMinutes = 30;
  /** Lecture du délai refusée (403), comme sans identite.lire. */
  estSessionRefusee = false;

  /** Durée absolue du tenant ; null : celle de la plateforme. */
  dureeAbsolueMinutes: number | null = null;

  lireParametresSession(): Promise<ParametresSession> {
    if (this.estSessionRefusee) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    return Promise.resolve({ inactiviteMinutes: this.inactiviteMinutes, dureeAbsolueMinutes: this.dureeAbsolueMinutes });
  }

  /** Mêmes règles que l'API : délai de 5 à 480 minutes, durée absolue facultative de 60 à 1440 minutes ; erreurs par champ. */
  definirParametresSession(saisie: SaisieParametresSession): Promise<void> {
    return this.executer(() => {
      const erreurs = [
        ...(saisie.inactiviteMinutes === null || saisie.inactiviteMinutes < 5 || saisie.inactiviteMinutes > 480
          ? [{ champ: "inactiviteMinutes", code: "identite.session.inactivite-invalide" }] : []),
        ...(saisie.dureeAbsolueMinutes !== null && (saisie.dureeAbsolueMinutes < 60 || saisie.dureeAbsolueMinutes > 1440)
          ? [{ champ: "dureeAbsolueMinutes", code: "identite.session.duree-absolue-invalide" }] : []),
      ];
      if (erreurs.length > 0) throw new ErreurApi(400, "commun.validation.invalide", erreurs);
      this.inactiviteMinutes = saisie.inactiviteMinutes ?? this.inactiviteMinutes;
      this.dureeAbsolueMinutes = saisie.dureeAbsolueMinutes;
    });
  }

  listerInstallations(): Promise<readonly InstallationPortee[]> {
    return Promise.resolve(this.installations);
  }

  /** Organisations partenaires du tenant (VF-01b) proposées au rattachement. */
  organisations: readonly OrganisationRattachable[] = [];
  /** Historique des appartenances de chaque utilisateur, la plus récente d'abord ; aucune en cours : aucun accès (ADR 0201). */
  readonly appartenances = new Map<string, PeriodeRattachement[]>();
  /** Jour du serveur, qui date les rattachements. */
  aujourdhui = "2026-12-23";
  /** Lecture de l'organisation d'un utilisateur refusée (403), comme sans identite.lire. */
  estOrganisationRefusee = false;

  listerOrganisations(): Promise<readonly OrganisationRattachable[]> {
    return Promise.resolve(this.organisations);
  }

  lireOrganisation(utilisateur: string): Promise<RattachementUtilisateur> {
    if (this.estOrganisationRefusee) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    const periodes = this.appartenances.get(utilisateur) ?? [];
    const enVigueur = periodes.find((periode) => periode.debut <= this.aujourdhui && (periode.fin === null || this.aujourdhui < periode.fin));
    return Promise.resolve({ enVigueur: enVigueur ?? null, periodes: [...periodes] });
  }

  /**
   * Même règle que l'API : une organisation partenaire du tenant, sinon 404 ; la période en cours se termine aujourd'hui et la
   * nouvelle commence aujourd'hui, ou se corrige si elle a commencé aujourd'hui ; la même cible ne change rien.
   */
  definirOrganisation(utilisateur: string, cible: CibleRattachement): Promise<void> {
    return this.executer(() => {
      if (cible.nature === "ORGANISATION_PARTENAIRE" && !this.organisations.some((candidate) => candidate.id === cible.partenaireId)) {
        throw new ErreurApi(404, "identite.organisation.introuvable");
      }
      const [enCours, ...anciennes] = this.separerEnCours(utilisateur);
      const nouvelle = { cible, debut: this.aujourdhui, fin: null };
      if (enCours === undefined) this.appartenances.set(utilisateur, [nouvelle, ...anciennes]);
      else if (JSON.stringify(enCours.cible) === JSON.stringify(cible)) this.appartenances.set(utilisateur, [enCours, ...anciennes]);
      else if (enCours.debut >= this.aujourdhui) this.appartenances.set(utilisateur, [{ ...enCours, cible }, ...anciennes]);
      else this.appartenances.set(utilisateur, [nouvelle, { ...enCours, fin: this.aujourdhui }, ...anciennes]);
    });
  }

  /** Même règle que l'API : un utilisateur inconnu rend 404 ; sans période en cours, sans effet. */
  retirerOrganisation(utilisateur: string): Promise<void> {
    return this.executer(() => {
      if (!this.utilisateurs.some((candidat) => candidat.id === utilisateur)) throw new ErreurApi(404, "identite.utilisateur.introuvable");
      const [enCours, ...anciennes] = this.separerEnCours(utilisateur);
      if (enCours === undefined) return;
      this.appartenances.set(utilisateur, enCours.debut >= this.aujourdhui ? anciennes : [{ ...enCours, fin: this.aujourdhui }, ...anciennes]);
    });
  }

  /** Période en cours d'abord (undefined s'il n'y en a pas), puis les périodes terminées. */
  private separerEnCours(utilisateur: string): [PeriodeRattachement | undefined, ...PeriodeRattachement[]] {
    const periodes = this.appartenances.get(utilisateur) ?? [];
    const enCours = periodes.find((periode) => periode.fin === null);
    return [enCours, ...periodes.filter((periode) => periode !== enCours)];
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
}
